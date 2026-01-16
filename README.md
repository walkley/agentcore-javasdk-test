# AWS Bedrock AgentCore Code Interpreter - Java SDK 示例

使用 AWS Java SDK v2 操作 Amazon Bedrock AgentCore Code Interpreter 的完整示例。

## 功能

- 会话管理（启动、停止）
- 执行 Python 代码
- 实时流式响应处理

## 前置要求

- Java 11+
- Maven 3.6+
- AWS 凭证配置（`aws configure`）
- IAM 权限：
  - `bedrock-agentcore:StartCodeInterpreterSession`
  - `bedrock-agentcore:InvokeCodeInterpreter`
  - `bedrock-agentcore:StopCodeInterpreterSession`

## 快速开始

```bash
# 编译
mvn clean compile

# 打包
mvn package

# 运行
java -cp "target/agentcore-code-interpreter-1.0.jar:$(mvn dependency:build-classpath -Dmdep.outputFile=/dev/stdout -q)" CodeInterpreterDemo
```

## 运行结果

```
AWS Bedrock AgentCore Code Interpreter 示例

1. 启动会话...
   会话 ID: 01KF1ZJ08QGH1487QC3Q8AVKVP

2. 执行 Python 代码
   >>> print('Hello from AWS!')
   Hello from AWS!

3. 执行数学计算
   >>> result = sum(range(1, 101)); print(f'Sum: {result}')
   Sum: 5050

4. 停止会话
   会话已停止

✓ 完成
```

## 代码示例

### 1. 启动会话

```java
BedrockAgentCoreClient client = BedrockAgentCoreClient.builder()
    .region(Region.US_EAST_1)
    .credentialsProvider(DefaultCredentialsProvider.create())
    .build();

StartCodeInterpreterSessionRequest request = StartCodeInterpreterSessionRequest.builder()
    .codeInterpreterIdentifier("aws.codeinterpreter.v1")
    .name("my-session")
    .sessionTimeoutSeconds(900)
    .build();

String sessionId = client.startCodeInterpreterSession(request).sessionId();
```

### 2. 执行代码（异步流式 API）

**重要**: `InvokeCodeInterpreter` 返回流式响应，必须使用异步客户端。

```java
// 创建异步客户端
BedrockAgentCoreAsyncClient asyncClient = BedrockAgentCoreAsyncClient.builder()
    .region(Region.US_EAST_1)
    .credentialsProvider(DefaultCredentialsProvider.create())
    .build();

// 构建请求
InvokeCodeInterpreterRequest request = InvokeCodeInterpreterRequest.builder()
    .codeInterpreterIdentifier("aws.codeinterpreter.v1")
    .sessionId(sessionId)
    .name("executeCode")
    .arguments(ToolArguments.builder()
        .language("python")
        .code("print('Hello World')")
        .build())
    .build();

// 创建流式响应处理器
InvokeCodeInterpreterResponseHandler handler = 
    InvokeCodeInterpreterResponseHandler.builder()
        .subscriber(event -> {
            event.accept(InvokeCodeInterpreterResponseHandler.Visitor.builder()
                .onResult(result -> {
                    // 处理执行结果
                    if (result.content() != null) {
                        result.content().forEach(content -> {
                            if (content.text() != null) {
                                System.out.println(content.text());
                            }
                        });
                    }
                })
                .build());
        })
        .onError(throwable -> {
            System.err.println("错误: " + throwable.getMessage());
        })
        .build();

// 执行并等待完成
asyncClient.invokeCodeInterpreter(request, handler).get();
```

### 3. 停止会话

```java
StopCodeInterpreterSessionRequest request = StopCodeInterpreterSessionRequest.builder()
    .codeInterpreterIdentifier("aws.codeinterpreter.v1")
    .sessionId(sessionId)
    .build();

client.stopCodeInterpreterSession(request);
```

## 技术要点

### 异步客户端的必要性

`InvokeCodeInterpreter` API 使用流式响应（类似 Server-Sent Events），因此：

- **同步客户端** (`BedrockAgentCoreClient`) - 用于会话管理
- **异步客户端** (`BedrockAgentCoreAsyncClient`) - 用于代码执行

这种设计允许实时接收代码执行结果，而不是等待所有输出完成后一次性返回。

### 响应处理器模式

流式 API 使用 `ResponseHandler` 模式：

1. **subscriber()** - 订阅事件流
2. **Visitor.onResult()** - 处理每个结果事件
3. **onError()** - 处理错误
4. **get()** - 阻塞等待流完成

### Maven 依赖

```xml
<dependency>
    <groupId>software.amazon.awssdk</groupId>
    <artifactId>bedrockagentcore</artifactId>
    <version>2.34.0</version>
</dependency>
```

## 参考

- [AWS SDK Java v2](https://github.com/aws/aws-sdk-java-v2)
- [Bedrock AgentCore API](https://docs.aws.amazon.com/bedrock-agentcore/latest/APIReference/)
- [Java SDK API 文档](https://sdk.amazonaws.com/java/api/latest/)

---
**SDK 版本**: 2.34.0 | **区域**: us-east-1
