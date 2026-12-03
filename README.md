# idaas-java-akless-tencent-adapter

[![Java Version](https://img.shields.io/badge/java-8%2B-blue)](https://www.java.com/)
[![License](https://img.shields.io/badge/license-Apache%202.0-green.svg)](LICENSE)
[![Development Status](https://img.shields.io/badge/status-Beta-orange)](https://github.com/cloud-idaas/idaas-java-akless-tencent-adapter)
[![Version](https://img.shields.io/badge/version-0.0.3--beta-blue)](https://github.com/cloud-idaas/idaas-java-akless-tencent-adapter)

English | [简体中文](README_zh.md)

Java SDK for the IDaaS (Identity as a Service) AKless Adapter — obtain STS temporary credentials through IDaaS PAM (Privileged Access Management) to access Tencent Cloud services without SecretKey.

## Features

- **AK-Free Authentication**: No long-term SecretKey required. Uses OIDC Token to obtain STS temporary credentials via IDaaS PAM, reducing the risk of credential leakage
- **Multi-SDK Adaptation**: Provides credential provider adapters for multiple Tencent Cloud official SDKs, including Tencent Cloud SDK and COS SDK
- **Auto Credential Refresh**: Built-in credential caching and expiration-based auto-refresh mechanism to ensure seamless credential rotation
- **Easy Integration**: Factory class provides one-line credential provider creation, minimizing integration cost

## Requirements

- Java >= 8
- Dependencies:
  - idaas-java-core-sdk >= 0.0.10-beta

## Installation

Add the following dependency to your `pom.xml`:

```xml
<dependency>
    <groupId>com.cloud-idaas</groupId>
    <artifactId>idaas-java-akless-tencent-adapter</artifactId>
    <version>0.0.3-beta</version>
</dependency>
```

## Prerequisites

This SDK depends on [idaas-java-core-sdk](https://mvnrepository.com/artifact/com.cloud-idaas/idaas-java-core-sdk). You need to complete the IDaaS Core SDK initialization before using this adapter.

1. Add the `idaas-java-core-sdk` dependency and complete the configuration. See [idaas-java-core-sdk README](https://github.com/cloud-idaas/idaas-java-core-sdk/blob/main/README.md) for details.

2. In the configuration file, set the `scope` to the IDaaS PAM built-in scope:

   ```json
   {
       "scope": "urn:cloud:idaas:pam|cloud_account_role:obtain_access_credential"
   }
   ```

3. Complete the IDaaS Core SDK initialization:

   ```java
   import com.cloud_idaas.core.factory.IDaaSCredentialProviderFactory;

   public class Sample {
    public static void main(String[] args) {
        IDaaSCredentialProviderFactory.init();
    }
   }
   ```

## Quick Start

The simplest way to use this SDK is through the `IDaaSPamAklessCredentialFactory` factory class:

```java
import com.tencentcloudapi.common.Credential;
import com.cloud_idaas.core.factory.IDaaSCredentialProviderFactory;
import com.cloud_idaas.adapter.tencentcloud.pam.IDaaSPamAklessCredentialFactory;
import com.cloud_idaas.adapter.tencentcloud.pam.IDaaSPamTencentCloudCredentialsProvider;

public class Sample {
    public static void main(String[] args) {
        // 1. Initialize IDaaS Core SDK
        IDaaSCredentialProviderFactory.init();
        // 2. Create Tencent Cloud credentials provider
        IDaaSPamTencentCloudCredentialsProvider credentialsProvider =
                IDaaSPamAklessCredentialFactory.getTencentCloudCredentialsProvider(
                        "your-role-arn", 1800
                );
        // 3. Get credentials
        Credential credential = credentialsProvider.getCredentials();
        System.out.println(credential.getSecretId());
        System.out.println(credential.getSecretKey());
        System.out.println(credential.getToken());
    }
}
```

## Usage Examples

### Tencent Cloud SDK (tencentcloud-sdk-java)

```java
import com.tencentcloudapi.common.Credential;
import com.tencentcloudapi.cls.v20201016.ClsClient;
import com.tencentcloudapi.cls.v20201016.models.DescribeTopicsRequest;
import com.tencentcloudapi.cls.v20201016.models.DescribeTopicsResponse;
import com.tencentcloudapi.cls.v20201016.models.TopicInfo;
import com.tencentcloudapi.common.profile.ClientProfile;
import com.tencentcloudapi.common.profile.HttpProfile;
import com.cloud_idaas.core.factory.IDaaSCredentialProviderFactory;
import com.cloud_idaas.adapter.tencentcloud.pam.IDaaSPamAklessCredentialFactory;
import com.cloud_idaas.adapter.tencentcloud.pam.IDaaSPamTencentCloudCredentialsProvider;

public class ListClsTopics {
    public static void main(String[] args) throws Exception {
        // Initialize
        IDaaSCredentialProviderFactory.init();
        // Create Tencent Cloud credentials provider
        IDaaSPamTencentCloudCredentialsProvider provider =
                IDaaSPamAklessCredentialFactory.getTencentCloudCredentialsProvider(
                        "your-role-arn", 1800
                );
        // Get credentials and use with Tencent Cloud SDK
        Credential credential = provider.getCredentials();
        HttpProfile httpProfile = new HttpProfile();
        httpProfile.setEndpoint("cls.tencentcloudapi.com");
        ClientProfile clientProfile = new ClientProfile();
        clientProfile.setHttpProfile(httpProfile);
        ClsClient client = new ClsClient(credential, "ap-guangzhou", clientProfile);

        // List CLS topics
        DescribeTopicsRequest request = new DescribeTopicsRequest();
        DescribeTopicsResponse response = client.DescribeTopics(request);
        for (TopicInfo topic : response.getTopics()) {
            System.out.println("TopicId: " + topic.getTopicId()
                    + " | TopicName: " + topic.getTopicName());
        }
    }
}
```

### COS (cos_api)

```java
import com.qcloud.cos.COSClient;
import com.qcloud.cos.ClientConfig;
import com.qcloud.cos.auth.COSCredentialsProvider;
import com.qcloud.cos.model.Bucket;
import com.qcloud.cos.region.Region;
import com.cloud_idaas.core.factory.IDaaSCredentialProviderFactory;
import com.cloud_idaas.adapter.tencentcloud.pam.IDaaSPamAklessCredentialFactory;
import com.cloud_idaas.adapter.tencentcloud.pam.IDaaSPamTencentCloudCOSCredentialsProvider;

public class ListCosBuckets {
    public static void main(String[] args) {
        // Initialize
        IDaaSCredentialProviderFactory.init();
        // Create COS credentials provider
        IDaaSPamTencentCloudCOSCredentialsProvider cosProvider =
                IDaaSPamAklessCredentialFactory.getTencentCloudCOSCredentialsProvider(
                        "your-role-arn", 1800
                );
        // Use with COS SDK
        ClientConfig clientConfig = new ClientConfig(new Region("ap-guangzhou"));
        COSClient cosClient = new COSClient(cosProvider, clientConfig);
        try {
            List<Bucket> buckets = cosClient.listBuckets();
            for (Bucket bucket : buckets) {
                System.out.println("Bucket: " + bucket.getName()
                        + " | Region: " + bucket.getLocation());
            }
        } finally {
            cosClient.shutdown();
        }
    }
}
```

## API Reference

### IDaaSPamAklessCredentialFactory

Factory class providing static methods to create credential providers.

| Method | Return Type | Description |
|--------|-------------|-------------|
| `getTencentCloudCredentialsProvider(String roleArn)` | `IDaaSPamTencentCloudCredentialsProvider` | Create a Tencent Cloud credentials provider |
| `getTencentCloudCOSCredentialsProvider(String roleArn)` | `IDaaSPamTencentCloudCOSCredentialsProvider` | Create a COS SDK credentials provider |

Both factory methods accept an optional second argument, `Integer durationSeconds`. The supported range is 900–43200 seconds. Omit it or pass `null` to use the PAM default.

### IDaaSPamTencentCloudCredentialsProvider.Builder

Use `IDaaSPamTencentCloudCredentialsProvider.builder()` to configure STS duration and prefetch behavior.

| Method | Default | Description |
|--------|---------|-------------|
| `durationSeconds(Integer seconds)` | Omitted | Requests 900 to 43200 seconds, subject to the cloud role's limit. Omit it or pass `null` to use the server default. |
| `asyncCredentialUpdateEnabled(boolean enabled)` | `true` | Prefetch runs in the background by default. Pass `false` to run prefetch on the calling thread. |

Refresh points use the credential's actual remaining lifetime at receipt. Prefetch starts at 2/3, and synchronous refresh starts at 4/5 if the cached credential is still current.

### Environment Variables

| Variable | Description |
|----------|-------------|
| `CLOUD_IDAAS_CONFIG_PATH` | IDaaS configuration file path (can also be specified via JVM parameter `cloud_idaas_config_path`) |

## Support & Feedback

- **Email**: cloudidaas@list.alibaba-inc.com
- **Issues**: For questions or suggestions, please submit an [Issue](https://github.com/cloud-idaas/idaas-java-akless-tencent-adapter/issues)

## License

This project is licensed under the [Apache License 2.0](LICENSE).
