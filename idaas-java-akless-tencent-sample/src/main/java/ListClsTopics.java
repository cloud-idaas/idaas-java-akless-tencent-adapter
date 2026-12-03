import com.cloud_idaas.adapter.tencentcloud.pam.IDaaSPamAklessCredentialFactory;
import com.cloud_idaas.adapter.tencentcloud.pam.IDaaSPamTencentCloudCredentialsProvider;
import com.cloud_idaas.core.factory.IDaaSCredentialProviderFactory;
import com.tencentcloudapi.cls.v20201016.ClsClient;
import com.tencentcloudapi.cls.v20201016.models.DescribeTopicsRequest;
import com.tencentcloudapi.cls.v20201016.models.DescribeTopicsResponse;
import com.tencentcloudapi.cls.v20201016.models.TopicInfo;
import com.tencentcloudapi.common.Credential;
import com.tencentcloudapi.common.profile.ClientProfile;
import com.tencentcloudapi.common.profile.HttpProfile;

public class ListClsTopics {

    public static void main(String[] args) throws Exception {
        // 1. Initialize IDaaS Core SDK
        IDaaSCredentialProviderFactory.init();

        // 2. Create TencentCloud credential via factory
        //    roleArn: the Cloud Account Role external identifier configured in IDaaS
        // Request 1800 seconds. Omit the duration to use the PAM default.
        IDaaSPamTencentCloudCredentialsProvider provider =
                IDaaSPamAklessCredentialFactory.getTencentCloudCredentialsProvider("your-role-arn", 1800);
        // This one-shot client uses a snapshot. Fetch fresh credentials for later requests.
        Credential credential = provider.getCredentials();

        // 3. Use TencentCloud credential to create TencentCloud client
        String region = "ap-guangzhou";
        HttpProfile httpProfile = new HttpProfile();
        httpProfile.setEndpoint("cls.tencentcloudapi.com");
        ClientProfile clientProfile = new ClientProfile();
        clientProfile.setHttpProfile(httpProfile);
        ClsClient client = new ClsClient(credential, region, clientProfile);

        // 4. Use TencentCloud client to call TencentCloud API
        // DescribeTopics: list CLS topics
        DescribeTopicsRequest request = new DescribeTopicsRequest();
        DescribeTopicsResponse response = client.DescribeTopics(request);
        for (TopicInfo topic : response.getTopics()) {
            System.out.println("TopicId: " + topic.getTopicId()
                    + " | TopicName: " + topic.getTopicName()
                    + " | LogsetId: " + topic.getLogsetId());
        }
    }
}
