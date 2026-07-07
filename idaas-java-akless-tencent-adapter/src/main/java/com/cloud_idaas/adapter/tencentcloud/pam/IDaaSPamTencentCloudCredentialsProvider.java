package com.cloud_idaas.adapter.tencentcloud.pam;

import com.cloud_idaas.adapter.tencentcloud.domain.constants.CredentialConstants;
import com.cloud_idaas.adapter.tencentcloud.domain.constants.RequestConstants;
import com.cloud_idaas.core.cache.RefreshResult;
import com.cloud_idaas.core.domain.constants.HttpConstants;
import com.cloud_idaas.core.exception.CredentialException;
import com.cloud_idaas.core.http.*;
import com.cloud_idaas.core.implementation.AbstractRefreshedCredentialProvider;
import com.cloud_idaas.core.provider.OidcTokenProvider;
import com.cloud_idaas.core.util.RequestUtil;
import com.google.gson.Gson;
import com.tencentcloudapi.common.Credential;
import com.tencentcloudapi.common.provider.CredentialsProvider;

import java.time.Instant;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class IDaaSPamTencentCloudCredentialsProvider
        extends AbstractRefreshedCredentialProvider<Credential>
        implements CredentialsProvider {

    private static final Gson GSON = new Gson();

    private final String roleArn;
    private volatile String oidcToken;
    private final OidcTokenProvider oidcTokenProvider;
    private int connectTimeout;
    private int readTimeout;
    private final String idaasInstanceId;
    private final String developerApiEndpoint;
    private final String developerApiPath;

    private IDaaSPamTencentCloudCredentialsProvider(BuilderImpl builder) {
        super(builder);

        if (builder.roleArn == null || builder.roleArn.isEmpty()) {
            throw new IllegalArgumentException("roleArn cannot be empty.");
        }
        if (builder.oidcTokenProvider == null) {
            throw new IllegalArgumentException("credentialProvider cannot be null.");
        }
        if (builder.idaasInstanceId == null || builder.idaasInstanceId.isEmpty()) {
            throw new IllegalArgumentException("idaasInstanceId cannot be empty.");
        }
        if (builder.developerApiEndpoint == null || builder.developerApiEndpoint.isEmpty()) {
            throw new IllegalArgumentException("developerApiEndpoint cannot be empty.");
        }

        this.roleArn = builder.roleArn;
        this.oidcTokenProvider = builder.oidcTokenProvider;
        this.connectTimeout = builder.connectionTimeout == null ? 5000 : builder.connectionTimeout;
        this.readTimeout = builder.readTimeout == null ? 10000 : builder.readTimeout;
        this.idaasInstanceId = builder.idaasInstanceId;
        this.developerApiEndpoint = builder.developerApiEndpoint;
        this.developerApiPath = String.format(RequestConstants.OBTAIN_ACCESS_CREDENTIAL_PATH, this.idaasInstanceId);
    }

    public static Builder builder() {
        return new BuilderImpl();
    }

    @Override
    public Credential getCredentials() {
        return this.getCachedResultSupplier().get();
    }

    @Override
    public RefreshResult<Credential> refreshCredential() {
        HttpClient client = HttpClientFactory.getDefaultHttpClient();
        return getNewSessionCredentials(client);
    }

    @SuppressWarnings("unchecked")
    public RefreshResult<Credential> getNewSessionCredentials(HttpClient client) {
        String token = oidcTokenProvider.getOidcToken();
        this.oidcToken = token;
        Map<String, String> queries = new HashMap<>();
        queries.put(RequestConstants.CLOUD_ACCOUNT_ROLE_EXTERNAL_ID, this.roleArn);
        String url = RequestUtil.composeUrl(this.developerApiEndpoint, this.developerApiPath, queries);
        Map<String, List<String>> headers = new HashMap<>();
        headers.put(HttpConstants.AUTHORIZATION_HEADER, Collections.singletonList(HttpConstants.BEARER + HttpConstants.SPACE + token));
        HttpRequest httpRequest = new HttpRequest.Builder()
                .httpMethod(HttpMethod.GET)
                .url(url)
                .headers(headers)
                .build();
        HttpResponse httpResponse = client.send(httpRequest);
        Map<String, Object> map = GSON.fromJson(httpResponse.getBody(), Map.class);
        if (null == map || !map.containsKey(CredentialConstants.CLOUD_ACCOUNT_ROLE_ACCESS_CREDENTIAL)) {
            throw new CredentialException(String.format("Error retrieving credentials from PAM result: %s.", httpResponse.getBody()));
        }
        Map<String, Object> result = (Map<String, Object>) map.get(CredentialConstants.CLOUD_ACCOUNT_ROLE_ACCESS_CREDENTIAL);
        if (null == result || !result.containsKey(CredentialConstants.TENCENT_CLOUD_STS_TOKEN)) {
            throw new CredentialException(String.format("Error retrieving credentials from PAM result: %s.", httpResponse.getBody()));
        }
        Map<String, String> stsResult = (Map<String, String>) result.get(CredentialConstants.TENCENT_CLOUD_STS_TOKEN);
        if (null == stsResult || !stsResult.containsKey(CredentialConstants.TENCENT_CLOUD_SECRET_ID) ||
                !stsResult.containsKey(CredentialConstants.TENCENT_CLOUD_SECRET_KEY) ||
                !stsResult.containsKey(CredentialConstants.TENCENT_CLOUD_TOKEN)) {
            throw new CredentialException(String.format("Error retrieving credentials from PAM result: %s.", httpResponse.getBody()));
        }
        long expirationMillis = RequestUtil.getUTCDate(stsResult.get(CredentialConstants.TENCENT_CLOUD_EXPIRATION)).getTime();
        long expirationSecs = expirationMillis / 1000;
        long nowSecs = System.currentTimeMillis() / 1000;
        long expiresIn = expirationSecs - nowSecs;

        Credential credential = new Credential(
                stsResult.get(CredentialConstants.TENCENT_CLOUD_SECRET_ID),
                stsResult.get(CredentialConstants.TENCENT_CLOUD_SECRET_KEY),
                stsResult.get(CredentialConstants.TENCENT_CLOUD_TOKEN)
        );

        Instant staleTime = Instant.ofEpochSecond(expirationSecs - expiresIn / 5);
        Instant prefetchTime = Instant.ofEpochSecond(expirationSecs - expiresIn / 3);

        return RefreshResult.builder(credential)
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

    public int getConnectTimeout() {
        return connectTimeout;
    }

    public void setConnectTimeout(int connectTimeout) {
        this.connectTimeout = connectTimeout;
    }

    public int getReadTimeout() {
        return readTimeout;
    }

    public void setReadTimeout(int readTimeout) {
        this.readTimeout = readTimeout;
    }
    public String getIdaasInstanceId() {
        return idaasInstanceId;
    }

    public String getDeveloperApiEndpoint() {
        return developerApiEndpoint;
    }

    public interface Builder
            extends AbstractRefreshedCredentialProvider.Builder<IDaaSPamTencentCloudCredentialsProvider, Builder> {

        Builder roleArn(String roleArn);

        Builder oidcTokenProvider(OidcTokenProvider oidcTokenProvider);

        Builder idaasInstanceId(String idaasInstanceId);

        Builder developerApiEndpoint(String developerApiEndpoint);

        Builder connectionTimeout(Integer connectionTimeout);

        Builder readTimeout(Integer readTimeout);

        @Override
        IDaaSPamTencentCloudCredentialsProvider build();
    }

    private static final class BuilderImpl
            extends AbstractRefreshedCredentialProvider.BuilderImpl<IDaaSPamTencentCloudCredentialsProvider, Builder>
            implements Builder {

        private String roleArn;
        private OidcTokenProvider oidcTokenProvider;
        private Integer connectionTimeout;
        private Integer readTimeout;
        private String idaasInstanceId;
        private String developerApiEndpoint;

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
