package mt.testspingai.controller;

import mt.testspingai.functions.CrowdTools;
import mt.testspingai.functions.LocationRequest;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.model.tool.ToolExecutionResult;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.function.FunctionToolCallback;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * @File FunctionCallContrallor
 * @Package mt.testspingai.controller
 * @Description TODO
 * @Author CodeCaptain
 * @Email code_captain@163.com
 * @Date 2026/12/25 14:48
 */
@RestController
@RequestMapping("/ai")
@Profile("multi")
public class FunctionCallController {
    private final ChatModel chatModel;
    private final ToolCallingManager toolCallingManager;

    public FunctionCallController(ChatModel chatModel, ToolCallingManager toolCallingManager, ToolCallingManager toolCallingManager1) {
        this.chatModel = chatModel;
        this.toolCallingManager = toolCallingManager1;
    }

    /**
     * 调用FunctionCall
     * @param message
     * @return
     */
    @GetMapping("/fc")
    public String fc(@RequestParam(value = "message", defaultValue = "上海外滩现在有多少人？") String message) {
        ToolCallback toolCallback = FunctionToolCallback.builder("getLocationAndNum", CrowdTools::getLocationAndNum)
                .description("查询指定地点当前人数，location 为地点名称，例如上海外滩")
                .inputType(LocationRequest.class)
                .build();

        // 用户信息
        OpenAiChatOptions openAiChatOptions = OpenAiChatOptions.builder()
                .model("qwen-plus")
                .temperature(0.2)
                .toolCallbacks(toolCallback)
                .build();

        Prompt prompt = new Prompt(message, openAiChatOptions);
        ChatResponse chatResponse = chatModel.call(prompt);

        while (chatResponse.hasToolCalls()) {
            ToolExecutionResult toolExecutionResult = toolCallingManager.executeToolCalls(prompt, chatResponse);

            if (toolExecutionResult.returnDirect()) {
                break;
            }

            prompt = new Prompt(toolExecutionResult.conversationHistory(), openAiChatOptions);

            chatResponse = chatModel.call(prompt);
        }

        return chatResponse.getResult().getOutput().getText();
    }
}
