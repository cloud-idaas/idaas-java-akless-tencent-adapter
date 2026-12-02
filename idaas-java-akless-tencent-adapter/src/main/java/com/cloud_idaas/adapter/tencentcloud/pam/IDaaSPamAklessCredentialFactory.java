package com.cloud_idaas.adapter.tencentcloud.pam;

import com.cloud_idaas.core.config.UserAgentContext;
import com.cloud_idaas.core.provider.IDaaSCredentialProvider;
import com.cloud_idaas.core.factory.IDaaSCredentialProviderFactory;

public class IDaaSPamAklessCredentialFactory {

    public static IDaaSPamTencentCloudCredentialsProvider getTencentCloudCredentialsProvider(String roleArn) {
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
                    .build();
        });
    }

    public static IDaaSPamTencentCloudCOSCredentialsProvider getTencentCloudCOSCredentialsProvider(String roleArn) {
        return new IDaaSPamTencentCloudCOSCredentialsProvider(getTencentCloudCredentialsProvider(roleArn));
    }
}
