package com.cloud_idaas.adapter.tencentcloud.pam;

import com.cloud_idaas.core.config.UserAgentContext;
import com.cloud_idaas.core.provider.IDaaSCredentialProvider;
import com.cloud_idaas.core.factory.IDaaSCredentialProviderFactory;

public class IDaaSPamAklessCredentialFactory {

    public static IDaaSPamTencentCloudCredentialsProvider getTencentCloudCredentialsProvider(String roleArn) {
        return getTencentCloudCredentialsProvider(roleArn, null);
    }

    /**
     * Creates a provider with an optional STS duration.
     *
     * @param roleArn cloud role ARN
     * @param durationSeconds requested duration from 900 to 43200 seconds, or null for the PAM default
     * @return credentials provider for the specified role
     * @throws IllegalArgumentException if the role is empty or the duration is out of range
     */
    public static IDaaSPamTencentCloudCredentialsProvider getTencentCloudCredentialsProvider(
            String roleArn, Integer durationSeconds) {
        IDaaSPamTencentCloudCredentialsProvider.validateRoleArn(roleArn);
        IDaaSPamTencentCloudCredentialsProvider.validateDurationSeconds(durationSeconds);
        // Both capturing the default scope and resolving its provider can initiate authentication.
        return UserAgentContext.withComponents(IDaaSPamTencentCloudCredentialsProvider.COMPONENTS, () -> {
            IDaaSCredentialProviderFactory.RequestContext context =
                    IDaaSCredentialProviderFactory.captureRequestContextWithProvider(null);
            IDaaSCredentialProvider provider = context.getCredentialProvider();
            return IDaaSPamTencentCloudCredentialsProvider.builder(context.getHttpConfiguration())
                    .staleValueBehavior(context.getStaleValueBehavior())
                    .oidcTokenProvider(provider)
                    .developerApiEndpoint(context.getDeveloperApiEndpoint())
                    .idaasInstanceId(context.getIdaasInstanceId())
                    .roleArn(roleArn)
                    .durationSeconds(durationSeconds)
                    .build();
        });
    }

    public static IDaaSPamTencentCloudCOSCredentialsProvider getTencentCloudCOSCredentialsProvider(String roleArn) {
        return getTencentCloudCOSCredentialsProvider(roleArn, null);
    }

    /**
     * Creates a COS provider with an optional STS duration.
     *
     * @param roleArn cloud role ARN
     * @param durationSeconds requested duration from 900 to 43200 seconds, or null for the PAM default
     * @return COS credentials provider for the specified role
     * @throws IllegalArgumentException if the role is empty or the duration is out of range
     */
    public static IDaaSPamTencentCloudCOSCredentialsProvider getTencentCloudCOSCredentialsProvider(
            String roleArn, Integer durationSeconds) {
        return new IDaaSPamTencentCloudCOSCredentialsProvider(
                getTencentCloudCredentialsProvider(roleArn, durationSeconds));
    }
}
