package com.cloud_idaas.adapter.tencentcloud.pam;

import com.qcloud.cos.auth.BasicSessionCredentials;
import com.qcloud.cos.auth.COSCredentials;
import com.qcloud.cos.auth.COSCredentialsProvider;
import com.tencentcloudapi.common.Credential;

public class IDaaSPamTencentCloudCOSCredentialsProvider implements COSCredentialsProvider, AutoCloseable {
    private final IDaaSPamTencentCloudCredentialsProvider owned;

    private final IDaaSPamTencentCloudCredentialsProvider coreProvider;

    /** Wrap a borrowed provider. The caller remains responsible for its lifetime. */
    public IDaaSPamTencentCloudCOSCredentialsProvider(IDaaSPamTencentCloudCredentialsProvider coreProvider) {
        this(coreProvider, null);
    }

    static IDaaSPamTencentCloudCOSCredentialsProvider owning(IDaaSPamTencentCloudCredentialsProvider provider) {
        return new IDaaSPamTencentCloudCOSCredentialsProvider(provider, provider);
    }

    private IDaaSPamTencentCloudCOSCredentialsProvider(IDaaSPamTencentCloudCredentialsProvider provider, IDaaSPamTencentCloudCredentialsProvider owned) {
        this.coreProvider = provider;
        this.owned = owned;
    }

    /** Release the provider created by the factory, if any. */
    @Override public void close() {
        if (owned != null) owned.close();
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
