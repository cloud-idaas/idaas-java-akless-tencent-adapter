package com.cloud_idaas.adapter.tencentcloud.pam;

import com.cloud_idaas.core.factory.IDaaSCredentialProviderFactory;

public class IDaaSPamAklessCredentialFactory {

    public static IDaaSPamTencentCloudCredentialsProvider getTencentCloudCredentialsProvider(String roleArn) {
        return IDaaSPamTencentCloudCredentialsProvider.builder()
                .oidcTokenProvider(IDaaSCredentialProviderFactory.getIDaaSCredentialProvider())
                .developerApiEndpoint(IDaaSCredentialProviderFactory.getDeveloperApiEndpoint())
                .idaasInstanceId(IDaaSCredentialProviderFactory.getIDaasInstanceId())
                .roleArn(roleArn)
                .build();
    }

    public static IDaaSPamTencentCloudCOSCredentialsProvider getTencentCloudCOSCredentialsProvider(String roleArn) {
        IDaaSPamTencentCloudCredentialsProvider provider = IDaaSPamTencentCloudCredentialsProvider.builder()
                .oidcTokenProvider(IDaaSCredentialProviderFactory.getIDaaSCredentialProvider())
                .developerApiEndpoint(IDaaSCredentialProviderFactory.getDeveloperApiEndpoint())
                .idaasInstanceId(IDaaSCredentialProviderFactory.getIDaasInstanceId())
                .roleArn(roleArn)
                .build();
        return new IDaaSPamTencentCloudCOSCredentialsProvider(provider);
    }
}
