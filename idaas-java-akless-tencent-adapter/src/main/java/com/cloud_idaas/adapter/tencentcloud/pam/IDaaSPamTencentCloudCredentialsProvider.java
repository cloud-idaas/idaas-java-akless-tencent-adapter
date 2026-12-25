package com.cloud_idaas.adapter.tencentcloud.pam;

import com.cloud_idaas.adapter.tencentcloud.domain.constants.CredentialConstants;
import com.cloud_idaas.adapter.tencentcloud.domain.constants.RequestConstants;
import com.cloud_idaas.core.cache.RefreshResult;
import com.cloud_idaas.core.cache.StaleValueBehavior;
import com.cloud_idaas.core.config.HttpConfiguration;
import com.cloud_idaas.core.config.UserAgentConfig;
import com.cloud_idaas.core.domain.constants.HttpConstants;
import com.cloud_idaas.core.exception.CredentialException;
import com.cloud_idaas.core.http.*;
import com.cloud_idaas.core.implementation.AbstractRefreshedCredentialProvider;
import com.cloud_idaas.core.provider.OidcTokenProvider;
import com.cloud_idaas.core.util.RequestUtil;
import com.cloud_idaas.core.util.CredentialJsonFields;
import com.tencentcloudapi.common.Credential;
import com.tencentcloudapi.common.provider.CredentialsProvider;

import java.time.Duration;
import java.time.Instant;
import java.time.Clock;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class IDaaSPamTencentCloudCredentialsProvider
        extends AbstractRefreshedCredentialProvider<Credential>
        implements CredentialsProvider, AutoCloseable {

    /** Release the adapter's managed HTTP pool, leaving injected clients untouched. */
    @Override public void close() {
        HttpClientFactory.closeOwnedClient(transport.client);
    }
    static final String COMPONENT = UserAgentConfig.component(
            IDaaSPamTencentCloudCredentialsProvider.class, "version.properties", "idaas-java-akless-tencent-adapter");
    static final List<String> COMPONENTS = Collections.singletonList(COMPONENT);


    private final String roleArn;
    private final Integer durationSeconds;
    private volatile String oidcToken;
    private final OidcTokenProvider oidcTokenProvider;
    private volatile Transport transport;

    private static final class Transport {
        final HttpConfiguration configuration;
        final HttpClient client;

        Transport(HttpConfiguration configuration, HttpClient client) {
            this.configuration = configuration;
            this.client = client;
        }
    }
    private final String idaasInstanceId;
    private final String developerApiEndpoint;
    private final String developerApiPath;

    private IDaaSPamTencentCloudCredentialsProvider(BuilderImpl builder) {
        super(builder);

        validateRoleArn(builder.roleArn);
        if (builder.oidcTokenProvider == null) {
            throw new IllegalArgumentException("credentialProvider cannot be null.");
        }
        if (builder.idaasInstanceId == null || builder.idaasInstanceId.isEmpty()) {
            throw new IllegalArgumentException("idaasInstanceId cannot be empty.");
        }
        if (builder.developerApiEndpoint == null || builder.developerApiEndpoint.trim().isEmpty()) {
            throw new IllegalArgumentException("developerApiEndpoint cannot be empty.");
        }

        this.roleArn = builder.roleArn;
        this.durationSeconds = builder.durationSeconds;
        validateDurationSeconds(durationSeconds);
        this.oidcTokenProvider = builder.oidcTokenProvider;
        HttpConfiguration configuration = HttpConfiguration.copy(builder.httpConfiguration);
        if (builder.connectionTimeout != null || builder.readTimeout != null) {
            requireAdapterManagedTimeouts(configuration);
        }
        if (builder.connectionTimeout != null) configuration.setConnectTimeout(builder.connectionTimeout);
        if (builder.readTimeout != null) configuration.setReadTimeout(builder.readTimeout);
        this.transport = new Transport(configuration, HttpClientFactory.createClient(configuration));
        this.idaasInstanceId = builder.idaasInstanceId;
        String endpoint = builder.developerApiEndpoint.trim().replaceAll("/+$", "");
        this.developerApiEndpoint = endpoint.contains("://") ? endpoint : "https://" + endpoint;
        this.developerApiPath = String.format(RequestConstants.OBTAIN_ACCESS_CREDENTIAL_PATH, this.idaasInstanceId);
    }

    static void validateRoleArn(String roleArn) {
        if (roleArn == null || roleArn.isEmpty()) {
            throw new IllegalArgumentException("roleArn cannot be empty.");
        }
    }

    static void validateDurationSeconds(Integer durationSeconds) {
        if (durationSeconds != null && (durationSeconds < 900 || durationSeconds > 43200)) {
            throw new IllegalArgumentException("durationSeconds must be between 900 and 43200 inclusive.");
        }
    }

    public static Builder builder() {
        return builder(new HttpConfiguration());
    }

    /** Creates an independent PAM transport using a snapshot of the supplied settings. */
    public static Builder builder(HttpConfiguration configuration) {
        return builder(configuration, Clock.systemUTC());
    }

    static Builder builder(HttpConfiguration configuration, Clock clock) {
        return new BuilderImpl(configuration, clock);
    }

    @Override
    public Credential getCredentials() {
        return this.getCachedResultSupplier().get();
    }

    @Override
    public RefreshResult<Credential> refreshCredential() {
        Transport current = transport;
        return getNewSessionCredentials(current.client, current.configuration);
    }

    public RefreshResult<Credential> getNewSessionCredentials(HttpClient client) {
        return getNewSessionCredentials(client, transport.configuration);
    }

    private RefreshResult<Credential> getNewSessionCredentials(HttpClient client, HttpConfiguration configuration) {
        String token = oidcTokenProvider.getOidcToken();
        RefreshResult<Credential> result = requestSessionCredentials(client, configuration, token);
        oidcToken = token;
        return result;
    }

    @Override
    protected RefreshResult<Credential> refreshForCache() {
        Transport current = transport;
        String token = oidcTokenProvider.getOidcToken();
        return requestSessionCredentials(current.client, current.configuration, token)
                .withCommitAction(() -> oidcToken = token);
    }

    private RefreshResult<Credential> requestSessionCredentials(HttpClient client, HttpConfiguration configuration, String token) {
        Map<String, String> queries = new HashMap<>();
        queries.put(RequestConstants.CLOUD_ACCOUNT_ROLE_EXTERNAL_ID, this.roleArn);
        if (durationSeconds != null) {
            queries.put(RequestConstants.DURATION_SECONDS, durationSeconds.toString());
        }
        String url = RequestUtil.composeUrl(this.developerApiEndpoint, this.developerApiPath, queries);
        Map<String, List<String>> headers = new HashMap<>();
        headers.put(HttpConstants.USER_AGENT, Collections.singletonList(
                UserAgentConfig.compose(configuration, COMPONENT)));
        headers.put(HttpConstants.AUTHORIZATION_HEADER, Collections.singletonList(HttpConstants.BEARER + HttpConstants.SPACE + token));
        HttpRequest httpRequest = new HttpRequest.Builder()
                .httpMethod(HttpMethod.GET)
                .url(url)
                .headers(headers)
                .build();
        HttpClient checkedClient = HttpClientFactory.forProvider(java.util.Objects.requireNonNull(client, "client"));
        HttpResponse httpResponse = checkedClient.send(httpRequest);
        CredentialJsonFields.PamStsCredential stsResult = CredentialJsonFields.readPamSts(httpResponse.getBody(),
                CredentialConstants.TENCENT_CLOUD_STS_TOKEN,
                CredentialConstants.TENCENT_CLOUD_SECRET_ID, CredentialConstants.TENCENT_CLOUD_SECRET_KEY,
                CredentialConstants.TENCENT_CLOUD_TOKEN);
        long expirationMillis = stsResult.getExpirationMillis();
        long now = clock.millis();
        if (expirationMillis <= now) {
            throw new CredentialException("ExpiredPamCredential", "PAM returned an expired credential.");
        }
        Instant expiry = Instant.ofEpochMilli(expirationMillis);
        Duration remaining = Duration.between(Instant.ofEpochMilli(now), expiry);

        Credential credential = new Credential(
                stsResult.get(CredentialConstants.TENCENT_CLOUD_SECRET_ID),
                stsResult.get(CredentialConstants.TENCENT_CLOUD_SECRET_KEY),
                stsResult.get(CredentialConstants.TENCENT_CLOUD_TOKEN)
        );

        Instant staleTime = expiry.minus(remaining.dividedBy(5));
        Instant prefetchTime = expiry.minus(remaining.dividedBy(3));

        return RefreshResult.builder(credential)
                .expiresAt(expiry)
                .preserveRefreshTimes()
                .staleTime(staleTime)
                .prefetchTime(prefetchTime)
                .build();
    }

    public String getRoleArn() {
        return roleArn;
    }

    public String getOIDCToken() {
        return oidcToken;
    }

    public OidcTokenProvider getOidcTokenProvider() {
        return oidcTokenProvider;
    }

    /** Returns the configuration snapshot's connect timeout; an injected client owns its socket settings. */
    public int getConnectTimeout() {
        return transport.configuration.getConnectTimeout();
    }

    /** Updates the adapter-owned transport. Configure an injected HTTP client directly. */
    public synchronized void setConnectTimeout(int connectTimeout) {
        applyTimeouts(connectTimeout, getReadTimeout());
    }

    /** Returns the configuration snapshot's read timeout; an injected client owns its socket settings. */
    public int getReadTimeout() {
        return transport.configuration.getReadTimeout();
    }

    /** Updates the adapter-owned transport. Configure an injected HTTP client directly. */
    public synchronized void setReadTimeout(int readTimeout) {
        applyTimeouts(getConnectTimeout(), readTimeout);
    }

    private void applyTimeouts(int connectTimeout, int readTimeout) {
        Transport current = transport;
        requireAdapterManagedTimeouts(current.configuration);
        HttpConfiguration updated = HttpConfiguration.copy(current.configuration);
        updated.setConnectTimeout(connectTimeout);
        updated.setReadTimeout(readTimeout);
        // Core derives the new timeouts from the owned client, sharing its pool and dispatcher.
        HttpClient client = ((DefaultOKHttpClientImp) current.client).withTimeouts(connectTimeout, readTimeout);
        transport = new Transport(updated, client);
    }

    private static void requireAdapterManagedTimeouts(HttpConfiguration configuration) {
        if (configuration.getHttpClient() != null) {
            throw new UnsupportedOperationException("Configure timeouts directly on the injected HTTP client.");
        }
    }

    public String getIdaasInstanceId() {
        return idaasInstanceId;
    }

    public String getDeveloperApiEndpoint() {
        return developerApiEndpoint;
    }

    public interface Builder
            extends AbstractRefreshedCredentialProvider.Builder<IDaaSPamTencentCloudCredentialsProvider, Builder> {

        /**
         * Configures fallback on SDK builders. Previously compiled third-party builders
         * retain the default implementation and may not support this option.
         */
        default Builder staleValueBehavior(StaleValueBehavior policy) {
            throw new UnsupportedOperationException("This builder does not support configuring the refresh policy");
        }

        Builder roleArn(String roleArn);

        /** Requests 900 to 43200 seconds, subject to the cloud role's limit. Null uses the server default. */
        default Builder durationSeconds(Integer durationSeconds) {
            throw new UnsupportedOperationException("This builder does not support configuring durationSeconds");
        }

        Builder oidcTokenProvider(OidcTokenProvider oidcTokenProvider);

        Builder idaasInstanceId(String idaasInstanceId);

        Builder developerApiEndpoint(String developerApiEndpoint);

        /** Overrides the adapter-owned transport's connect timeout. */
        Builder connectionTimeout(Integer connectionTimeout);

        /** Overrides the adapter-owned transport's read timeout. */
        Builder readTimeout(Integer readTimeout);

        @Override
        IDaaSPamTencentCloudCredentialsProvider build();
    }

    private static final class BuilderImpl
            extends AbstractRefreshedCredentialProvider.BuilderImpl<IDaaSPamTencentCloudCredentialsProvider, Builder>
            implements Builder {

        private final HttpConfiguration httpConfiguration;

        private BuilderImpl(HttpConfiguration configuration, Clock clock) {
            asyncCredentialUpdateEnabled(true);
            withClock(clock);
            staleValueBehavior(StaleValueBehavior.LENIENT);
            coldStartThrottlingRetryEnabled(true);
            this.httpConfiguration = HttpConfiguration.copy(java.util.Objects.requireNonNull(configuration, "configuration"));
        }

        private String roleArn;
        private Integer durationSeconds;
        private OidcTokenProvider oidcTokenProvider;
        private Integer connectionTimeout;
        private Integer readTimeout;
        private String idaasInstanceId;
        private String developerApiEndpoint;

        @Override
        public Builder staleValueBehavior(StaleValueBehavior policy) {
            return super.staleValueBehavior(policy);
        }

        @Override
        public Builder durationSeconds(Integer durationSeconds) {
            this.durationSeconds = durationSeconds;
            return this;
        }

        @Override
        public Builder roleArn(String roleArn) {
            this.roleArn = roleArn;
            return this;
        }

        @Override
        public Builder oidcTokenProvider(OidcTokenProvider oidcTokenProvider) {
            this.oidcTokenProvider = oidcTokenProvider;
            return this;
        }

        @Override
        public Builder connectionTimeout(Integer connectionTimeout) {
            this.connectionTimeout = connectionTimeout;
            return this;
        }

        @Override
        public Builder readTimeout(Integer readTimeout) {
            this.readTimeout = readTimeout;
            return this;
        }

        @Override
        public Builder idaasInstanceId(String idaasInstanceId) {
            this.idaasInstanceId = idaasInstanceId;
            return this;
        }

        @Override
        public Builder developerApiEndpoint(String developerApiEndpoint) {
            this.developerApiEndpoint = developerApiEndpoint;
            return this;
        }

        @Override
        public IDaaSPamTencentCloudCredentialsProvider build() {
            return new IDaaSPamTencentCloudCredentialsProvider(this);
        }
    }
}
