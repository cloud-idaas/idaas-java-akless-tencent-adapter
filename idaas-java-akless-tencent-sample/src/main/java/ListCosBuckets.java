import com.cloud_idaas.adapter.tencentcloud.pam.IDaaSPamAklessCredentialFactory;
import com.cloud_idaas.adapter.tencentcloud.pam.IDaaSPamTencentCloudCOSCredentialsProvider;
import com.cloud_idaas.core.factory.IDaaSCredentialProviderFactory;
import com.qcloud.cos.COSClient;
import com.qcloud.cos.ClientConfig;
import com.qcloud.cos.model.Bucket;
import com.qcloud.cos.region.Region;

import java.util.List;

public class ListCosBuckets {

    public static void main(String[] args) {
        // 1. Initialize IDaaS Core SDK
        IDaaSCredentialProviderFactory.init();

        // 2. Create TencentCloud COS credential provider via factory
        //    roleArn: the Cloud Account Role external identifier configured in IDaaS
        // Request 1800 seconds. Omit the duration to use the PAM default.
        IDaaSPamTencentCloudCOSCredentialsProvider credentialsProvider =
                IDaaSPamAklessCredentialFactory.getTencentCloudCOSCredentialsProvider("your-role-arn", 1800);

        // 3. Create TencentCloud COS client via credential provider
        ClientConfig clientConfig = new ClientConfig(new Region("ap-guangzhou"));
        COSClient cosClient = new COSClient(credentialsProvider, clientConfig);

        // 4. Use TencentCloud COS client to call TencentCloud API
        // listBuckets: list COS buckets
        try {
            List<Bucket> buckets = cosClient.listBuckets();
            for (Bucket bucket : buckets) {
                System.out.println("Bucket: " + bucket.getName()
                        + " | Region: " + bucket.getLocation()
                        + " | CreateDate: " + bucket.getCreationDate());
            }
        } finally {
            cosClient.shutdown();
        }
    }
}
