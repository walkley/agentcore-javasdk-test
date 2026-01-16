import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.bedrockagentcore.BedrockAgentCoreAsyncClient;
import software.amazon.awssdk.services.bedrockagentcore.BedrockAgentCoreClient;
import software.amazon.awssdk.services.bedrockagentcore.model.*;

/**
 * AWS Bedrock AgentCore Code Interpreter 示例
 * 
 * 演示如何使用 Java SDK 创建会话并执行 Python 代码
 */
public class CodeInterpreterDemo {
    
    private static final String CODE_INTERPRETER_ID = "aws.codeinterpreter.v1";
    private static final Region REGION = Region.US_EAST_1;
    
    public static void main(String[] args) {
        System.out.println("AWS Bedrock AgentCore Code Interpreter 示例\n");
        
        // 创建同步客户端（用于会话管理）
        try (BedrockAgentCoreClient syncClient = BedrockAgentCoreClient.builder()
                .region(REGION)
                .credentialsProvider(DefaultCredentialsProvider.create())
                .build()) {
            
            // 创建异步客户端（用于代码执行）
            BedrockAgentCoreAsyncClient asyncClient = BedrockAgentCoreAsyncClient.builder()
                    .region(REGION)
                    .credentialsProvider(DefaultCredentialsProvider.create())
                    .build();
            
            // 1. 启动会话
            System.out.println("1. 启动会话...");
            String sessionId = startSession(syncClient);
            System.out.println("   会话 ID: " + sessionId + "\n");
            
            // 2. 执行 Python 代码
            System.out.println("2. 执行 Python 代码");
            System.out.println("   >>> print('Hello from AWS!')");
            executeCode(asyncClient, sessionId, "print('Hello from AWS!')");
            
            // 3. 执行数学计算
            System.out.println("3. 执行数学计算");
            System.out.println("   >>> result = sum(range(1, 101)); print(f'Sum: {result}')");
            executeCode(asyncClient, sessionId, 
                "result = sum(range(1, 101))\nprint(f'Sum: {result}')");
            
            // 4. 停止会话
            System.out.println("4. 停止会话");
            stopSession(syncClient, sessionId);
            System.out.println("   会话已停止\n");
            
            System.out.println("✓ 完成");
            
            asyncClient.close();
            
        } catch (BedrockAgentCoreException e) {
            System.err.println("\nAWS 错误: " + e.awsErrorDetails().errorCode());
            System.err.println("消息: " + e.awsErrorDetails().errorMessage());
        } catch (Exception e) {
            System.err.println("\n错误: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * 启动 Code Interpreter 会话
     */
    private static String startSession(BedrockAgentCoreClient client) {
        StartCodeInterpreterSessionRequest request = StartCodeInterpreterSessionRequest.builder()
                .codeInterpreterIdentifier(CODE_INTERPRETER_ID)
                .name("demo-session-" + System.currentTimeMillis())
                .sessionTimeoutSeconds(900)
                .build();
        
        StartCodeInterpreterSessionResponse response = client.startCodeInterpreterSession(request);
        return response.sessionId();
    }
    
    /**
     * 执行 Python 代码
     * 
     * 注意：InvokeCodeInterpreter 是流式 API，必须使用异步客户端
     */
    private static void executeCode(
            BedrockAgentCoreAsyncClient asyncClient, 
            String sessionId, 
            String code) {
        
        try {
            // 构建请求
            InvokeCodeInterpreterRequest request = InvokeCodeInterpreterRequest.builder()
                    .codeInterpreterIdentifier(CODE_INTERPRETER_ID)
                    .sessionId(sessionId)
                    .name("executeCode")
                    .arguments(ToolArguments.builder()
                            .language("python")
                            .code(code)
                            .build())
                    .build();
            
            // 创建流式响应处理器
            InvokeCodeInterpreterResponseHandler handler = 
                InvokeCodeInterpreterResponseHandler.builder()
                    .subscriber(event -> {
                        // 使用 Visitor 模式处理事件
                        event.accept(InvokeCodeInterpreterResponseHandler.Visitor.builder()
                            .onResult(result -> {
                                // 输出执行结果
                                if (result.content() != null) {
                                    result.content().forEach(content -> {
                                        if (content.text() != null) {
                                            System.out.print("   " + content.text());
                                        }
                                    });
                                }
                                
                                // 处理错误
                                if (Boolean.TRUE.equals(result.isError())) {
                                    System.err.println("   [错误] 代码执行失败");
                                    if (result.structuredContent() != null 
                                        && result.structuredContent().stderr() != null) {
                                        System.err.println("   " + result.structuredContent().stderr());
                                    }
                                }
                            })
                            .build());
                    })
                    .onError(throwable -> {
                        System.err.println("   错误: " + throwable.getMessage());
                    })
                    .build();
            
            // 执行并等待完成
            asyncClient.invokeCodeInterpreter(request, handler).get();
            
        } catch (Exception e) {
            System.err.println("   执行失败: " + e.getMessage());
        }
    }
    
    /**
     * 停止 Code Interpreter 会话
     */
    private static void stopSession(BedrockAgentCoreClient client, String sessionId) {
        StopCodeInterpreterSessionRequest request = StopCodeInterpreterSessionRequest.builder()
                .codeInterpreterIdentifier(CODE_INTERPRETER_ID)
                .sessionId(sessionId)
                .build();
        
        client.stopCodeInterpreterSession(request);
    }
}
