package mt.testspingai.functions;

/**
 * @File LocationNameFunction
 * @Package mt.testspingai.functions
 * @Description TODO
 * @Author CodeCaptain
 * @Email code_captain@163.com
 * @Date 2026/12/28 11:20
 */
public class LocationNameFunction implements Function<LocationNameFunction> {
    @Override
    public Response apply(Request request) {

    }

    // 蜜蜂雷
    public record Request(String name, String location) {}
}
