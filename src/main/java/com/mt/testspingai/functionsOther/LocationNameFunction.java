package mt.testspingai.functionsOther;

import java.util.function.Function;

/**
 * @File LocationNameFunction
 * @Package mt.testspingai.functions
 * @Description 使用密封类的另一种写法，直接用该类
 * @Author CodeCaptain
 * @Email code_captain@163.com
 * @Date 2026/12/28 11:20
 */
public class LocationNameFunction implements Function<LocationNameFunction.Request, LocationNameFunction.Response> {
    @Override
    public Response apply(Request request) {
        if (request.location.isEmpty() || request.name.isEmpty()) {
            return new Response("参数缺失，无需function-call，正常响应即可...");
        }

        return new Response("有12562人。");
    }

    // 密封类
    public record Request(String name, String location) {}

    // 最终响应AI
    public record Response(String message) {}
}
