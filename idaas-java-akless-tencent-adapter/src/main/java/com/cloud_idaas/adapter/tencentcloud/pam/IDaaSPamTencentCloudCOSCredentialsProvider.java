package com.cloud_idaas.adapter.tencentcloud.pam;

import com.qcloud.cos.auth.BasicSessionCredentials;
import com.qcloud.cos.auth.COSCredentials;
import com.qcloud.cos.auth.COSCredentialsProvider;
import com.tencentcloudapi.common.Credential;

public class IDaaSPamTencentCloudCOSCredentialsProvider implements COSCredentialsProvider {

    private final IDaaSPamTencentCloudCredentialsProvider coreProvider;

    public IDaaSPamTencentCloudCOSCredentialsProvider(IDaaSPamTencentCloudCredentialsProvider coreProvider) {
        this.coreProvider = coreProvider;
    }

    @Override
    public COSCredentials getCredentials() {
        Credential credential = coreProvider.getCredentials();
        return new BasicSessionCredentials(credential.getSecretId(), credential.getSecretKey(), credential.getToken());
    }

    @Override
    public void refresh() {
    }
}
