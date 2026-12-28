package mt.testspingai.functions;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

/**
 * @File CrowdTools
 * @Package mt.testspingai.tools
 * @Description TODO
 * @Author CodeCaptain
 * @Email code_captain@163.com
 * @Date 2026/12/25 15:25
 */
public class CrowdTools {
    @Tool(description = "查询指定地点当前人数")
    public static CrowdInfo getLocationAndNum(@ToolParam(description = "地点名称，例如上海外滩") LocationRequest request) {
        // 自行替换相关可以调用的第三方接口即可
        return new CrowdInfo(request.location(), 1280, "演示数据");
    }
}
