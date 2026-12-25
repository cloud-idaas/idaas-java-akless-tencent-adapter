# idaas-java-akless-tencent-adapter

[![Java Version](https://img.shields.io/badge/java-8%2B-blue)](https://www.java.com/)
[![License](https://img.shields.io/badge/license-Apache%202.0-green.svg)](LICENSE)
[![Development Status](https://img.shields.io/badge/status-Beta-orange)](https://github.com/cloud-idaas/idaas-java-akless-tencent-adapter)
[![Version](https://img.shields.io/badge/version-0.0.4--beta-blue)](https://github.com/cloud-idaas/idaas-java-akless-tencent-adapter)

English | [简体中文](README_zh.md)

Java SDK for the IDaaS (Identity as a Service) AKless Adapter — obtain STS temporary credentials through IDaaS PAM (Privileged Access Management) to access Tencent Cloud services without SecretKey.

## HTTPS proxy

Call `close()` on the PAM credentials provider after use. Only its SDK-managed HTTP pool is released. Injected HTTP clients remain caller-owned.

The factory retains the Core proxy snapshot for IDaaS STS requests. Use the provider builder with an explicit `HttpConfiguration` to select a different route. Cloud service clients use their own transport settings.

## Features

- **AK-Free Authentication**: No long-term SecretKey required. Uses OIDC Token to obtain STS temporary credentials via IDaaS PAM, reducing the risk of credential leakage
- **Multi-SDK Adaptation**: Provides credential provider adapters for multiple Tencent Cloud official SDKs, including Tencent Cloud SDK and COS SDK
- **Auto Credential Refresh**: Built-in credential caching and expiration-based auto-refresh mechanism to ensure seamless credential rotation
- **Easy Integration**: Factory class provides one-line credential provider creation, minimizing integration cost

## Requirements

- Java >= 8
- Dependencies:
  - idaas-java-core-sdk >= 0.1.0-beta

## Installation

Add the following dependency to your `pom.xml`:

```xml
<dependency>
    <groupId>com.cloud-idaas</groupId>
    <artifactId>idaas-java-akless-tencent-adapter</artifactId>
    <version>0.1.0-beta</version>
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
import java.util.List;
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

## Upgrading to 0.1.0-beta

A safe service code such as `service_unavailable` can replace the numeric fallback `503`. Use the HTTP status for status checks. HTTP 4xx remains `ClientException` and 5xx remains `ServerException`. Pass the caught exception to `com.cloud_idaas.core.exception.ErrorClassifier.classify(error)` and use `getKind()`, `isThrottling()` and `isRetryable()` to decide how to handle it. Record `getRequestId()` when available. Avoid logging response bodies or credentials.

Ordinary renewal failures keep valid credentials. Before the stale threshold, failed prefetch allows continued use. At that threshold only `LENIENT` can fall back after a failed refresh. `STRICT` reports failure. Both modes observe cooldowns of 1, 2, 4, 8 and then 10 seconds with up to 20% added jitter. A valid `Retry-After` can extend the wait up to 60 seconds.

Cold starts have no local cooldown. Expiration clears the previous local cooldown once and preserves server limits. The first eligible call starts one shared refresh. Failure starts a new cooldown at one second. Expired credentials are never returned.

Only throttling without valid STS credentials triggers up to three short retries by the shared refresh. The 2-second budget limits scheduled backoffs. A late wake-up counts against future waits. The scheduled retry still runs if the 3500 ms budget and caller deadline allow it. The 3,500 ms budget includes network time and sleep and limits when another retry may start. An in-flight request can still succeed later. A waiter can time out independently.

On HTTP 500, `UnauthorizedOperation` is an authorization denial even though the outer exception is a server error.

## Support & Feedback

- **Email**: cloudidaas@list.alibaba-inc.com
- **Issues**: For questions or suggestions, please submit an [Issue](https://github.com/cloud-idaas/idaas-java-akless-tencent-adapter/issues)

## License

This project is licensed under the [Apache License 2.0](LICENSE).
