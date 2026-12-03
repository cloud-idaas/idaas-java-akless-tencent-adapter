# idaas-java-akless-tencent-adapter

[![Java Version](https://img.shields.io/badge/java-8%2B-blue)](https://www.java.com/)
[![License](https://img.shields.io/badge/license-Apache%202.0-green.svg)](LICENSE)
[![Development Status](https://img.shields.io/badge/status-Beta-orange)](https://github.com/cloud-idaas/idaas-java-akless-tencent-adapter)
[![Version](https://img.shields.io/badge/version-0.0.3--beta-blue)](https://github.com/cloud-idaas/idaas-java-akless-tencent-adapter)

简体中文 | [English](README.md)

IDaaS（身份即服务）AKless 适配器的 Java SDK —— 通过 IDaaS PAM（特权访问管理）获取 STS 临时凭证，实现无 SecretKey 访问腾讯云服务。

## 功能特性

- **无 AK 认证**：无需长期 SecretKey，使用 OIDC Token 通过 IDaaS PAM 获取 STS 临时凭证，降低凭证泄露风险
- **多 SDK 适配**：为多个腾讯云官方 SDK 提供凭证提供器适配，包括腾讯云 SDK 和 COS SDK
- **自动凭证刷新**：内置凭证缓存和基于过期时间的自动刷新机制，确保凭证无缝轮转
- **简单集成**：工厂类提供一行代码创建凭证提供器，最大程度降低集成成本

## 环境要求

- Java >= 8
- 依赖：
  - idaas-java-core-sdk >= 0.0.10-beta

## 安装

在 `pom.xml` 中添加以下依赖：

```xml
<dependency>
    <groupId>com.cloud-idaas</groupId>
    <artifactId>idaas-java-akless-tencent-adapter</artifactId>
    <version>0.0.3-beta</version>
</dependency>
```

## 前置准备

在 IDaaS EIAM 中创建云账号及云角色，详情请参见：[云身份管理](https://help.aliyun.com/zh/idaas/eiam/user-guide/cloud-identity-management?spm=a2c4g.11186623.help-menu-111120.d_2_4_0.23185878G5pLzG)

本 SDK 依赖 [idaas-java-core-sdk](https://mvnrepository.com/artifact/com.cloud-idaas/idaas-java-core-sdk)，使用本适配器前需要先完成 IDaaS Core SDK 的初始化。

1. 添加 `idaas-java-core-sdk` 依赖并完成配置，详情参见 [idaas-java-core-sdk README](https://github.com/cloud-idaas/idaas-java-core-sdk/blob/main/README_zh.md)。

2. 在配置文件中，将 `scope` 设置为 IDaaS PAM 内置 scope：

   ```json
   {
       "scope": "urn:cloud:idaas:pam|cloud_account_role:obtain_access_credential"
   }
   ```

3. 完成 IDaaS Core SDK 初始化：

   ```java
   import com.cloud_idaas.core.factory.IDaaSCredentialProviderFactory;

   public class Sample {
    public static void main(String[] args) {
        IDaaSCredentialProviderFactory.init();
    }
   }
   ```

## 快速开始

最简单的使用方式是通过 `IDaaSPamAklessCredentialFactory` 工厂类：

```java
import com.tencentcloudapi.common.Credential;
import com.cloud_idaas.core.factory.IDaaSCredentialProviderFactory;
import com.cloud_idaas.adapter.tencentcloud.pam.IDaaSPamAklessCredentialFactory;
import com.cloud_idaas.adapter.tencentcloud.pam.IDaaSPamTencentCloudCredentialsProvider;

public class Sample {
    public static void main(String[] args) {
        // 1. 初始化 IDaaS Core SDK
        IDaaSCredentialProviderFactory.init();
        // 2. 创建腾讯云凭证提供器
        IDaaSPamTencentCloudCredentialsProvider credentialsProvider =
                IDaaSPamAklessCredentialFactory.getTencentCloudCredentialsProvider(
                        "your-role-arn", 1800
                );
        // 3. 获取凭证
        Credential credential = credentialsProvider.getCredentials();
        System.out.println(credential.getSecretId());
        System.out.println(credential.getSecretKey());
        System.out.println(credential.getToken());
    }
}
```

## 使用示例

### 腾讯云 SDK (tencentcloud-sdk-java)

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
        // 初始化
        IDaaSCredentialProviderFactory.init();
        // 创建腾讯云凭证提供器
        IDaaSPamTencentCloudCredentialsProvider provider =
                IDaaSPamAklessCredentialFactory.getTencentCloudCredentialsProvider(
                        "your-role-arn", 1800
                );
        // 获取凭证并配合腾讯云 SDK 使用
        Credential credential = provider.getCredentials();
        HttpProfile httpProfile = new HttpProfile();
        httpProfile.setEndpoint("cls.tencentcloudapi.com");
        ClientProfile clientProfile = new ClientProfile();
        clientProfile.setHttpProfile(httpProfile);
        ClsClient client = new ClsClient(credential, "ap-guangzhou", clientProfile);

        // 查询 CLS 日志主题列表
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
        // 初始化
        IDaaSCredentialProviderFactory.init();
        // 创建 COS 凭证提供器
        IDaaSPamTencentCloudCOSCredentialsProvider cosProvider =
                IDaaSPamAklessCredentialFactory.getTencentCloudCOSCredentialsProvider(
                        "your-role-arn", 1800
                );
        // 配合 COS SDK 使用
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

## API 参考

### IDaaSPamAklessCredentialFactory

工厂类，提供静态方法创建凭证提供器。

| 方法 | 返回类型 | 描述 |
|------|----------|------|
| `getTencentCloudCredentialsProvider(String roleArn)` | `IDaaSPamTencentCloudCredentialsProvider` | 创建腾讯云凭证提供器 |
| `getTencentCloudCOSCredentialsProvider(String roleArn)` | `IDaaSPamTencentCloudCOSCredentialsProvider` | 创建 COS SDK 凭证提供器 |

两个工厂方法都支持可选的第二个参数 `Integer durationSeconds`，范围为 900–43200 秒。省略或传 `null` 时使用 PAM 默认值。

### IDaaSPamTencentCloudCredentialsProvider.Builder

通过 `IDaaSPamTencentCloudCredentialsProvider.builder()` 配置 STS 有效期和预取行为。

| 方法 | 默认值 | 说明 |
|------|--------|------|
| `durationSeconds(Integer seconds)` | 省略 | 请求 900 至 43200 秒有效期，实际受云角色限制。省略或传入 `null` 时使用服务端默认值。 |
| `asyncCredentialUpdateEnabled(boolean enabled)` | `true` | 默认在后台预取。设为 `false` 时，预取在调用线程执行。 |

刷新点按 SDK 收到凭证时的实际剩余寿命计算。经过 2/3 时开始预取，经过 4/5 时若缓存尚未更新，则同步刷新。

### 环境变量

| 变量名 | 描述 |
|--------|------|
| `CLOUD_IDAAS_CONFIG_PATH` | IDaaS 配置文件路径（也可通过 JVM 参数 `cloud_idaas_config_path` 指定） |

## 支持与反馈

- **邮箱**：cloudidaas@list.alibaba-inc.com
- **问题反馈**：如有问题或建议，请提交 [Issue](https://github.com/cloud-idaas/idaas-java-akless-tencent-adapter/issues)

## 许可证

本项目基于 [Apache License 2.0](LICENSE) 许可证授权。
