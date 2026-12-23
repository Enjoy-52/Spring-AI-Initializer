# 【七】百炼文生图：qwen-image-3.0 实战

## 背景

对话跑通之后，下一步是让模型画图。百炼文生图接到项目里之后，当时访问接口出现过“没有反应”：HTTP 200，但页面是空的。原因是 `qwen-image-3.0` 默认同步返回图片 URL，代码却只取了 `b64_json`。

对应样例：

- `pom.xml` 增加 `spring-ai-alibaba-starter-dashscope`
- `application.yaml` 打开 `spring.ai.dashscope.image`
- `/ai/bailian/text2img` 调用 `qwen-image-3.0`

## 工作流程

1. 引入 Spring AI Alibaba DashScope Starter；
2. 配置百炼 API Key，对话兼容地址和图片原生地址分开；
3. 注入自动配置的 `dashScopeImageModel`；
4. 调用 `ImageModel`，优先取 URL，没有 URL 再回退 Base64；
5. 用浏览器直接预览生成结果。

## 开发工具

| 工具 / 依赖 | 版本 | 备注 |
| --- | --- | --- |
| Spring AI Alibaba | 2.1.0.1 | `spring-ai-alibaba-starter-dashscope` |
| 图片模型 | qwen-image-3.0 | 云端模型，本地显卡不参与推理 |
| 图片尺寸 | 1024*1024 | 样例默认值 |
| 环境变量 | DASHSCOPE_API_KEY | 与对话共用 |

## 问题

文生图接入时，实际踩过这些点：

1. 继续拿 OpenAI 图片接口的写法去调百炼；
2. import 到了枚举或原始响应类型，编译能过、运行类型不对；
3. `ImageModel` 误注入成了 `qwenChatModel`；
4. 环境变量名叫 `DASHSCOPE_API_KEY`，自动配置默认读取的却是另一套名字，必须在 yaml 里显式映射；
5. 只处理 Base64，页面空白。

## 前置工作

1. 百炼控制台开通 `qwen-image-3.0`；
2. 确认 `DASHSCOPE_API_KEY` 已写入本机环境变量；
3. 重启 IDEA / 终端。

说明：`qwen-image-3.0` 是云端模型，没有开放权重。本机不需要为这个接口单独准备大显存显卡。如果要本地部署，只能换开源近似模型，效果不能直接等同于 3.0。

## 操作步骤

### 步骤 1：增加依赖

```xml
<spring-ai-alibaba.version>2.1.0.1</spring-ai-alibaba.version>

<dependency>
    <groupId>com.alibaba.cloud.ai</groupId>
    <artifactId>spring-ai-alibaba-starter-dashscope</artifactId>
</dependency>
```

同时在 `dependencyManagement` 中导入 `spring-ai-alibaba-extensions-bom`。

### 步骤 2：打开图片模型配置

默认启动文件是 `application.yaml`，需要写在这里：

```yaml
spring:
  ai:
    model:
      chat: none
      image: dashscope
    dashscope:
      # 从环境变量 DASHSCOPE_API_KEY 读取，请自行配置
      api-key: ${DASHSCOPE_API_KEY:}
      image:
        enabled: true
        model: qwen-image-3.0
```

注意字段名是 `enabled`。如果写成 `enable`，配置不会按预期生效。

对话继续使用：

```text
https://dashscope.aliyuncs.com/compatible-mode/v1
```

图片走百炼原生接口，这两套地址不要互相替换。

### 步骤 3：注入正确的 ImageModel

```java
@Qualifier("dashScopeImageModel") ImageModel imageModel
```

Bean 名称来自 DashScope 自动配置。不要复用 `qwenChatModel`。

### 步骤 4：实现文生图接口

当前路径是 `/ai/bailian/text2img`。浏览器大小写不敏感时，旧地址有时也能打到，正式调用请用小写。

```java
@GetMapping(path = "/bailian/text2img")
public String text2img(@RequestParam(value = "message", defaultValue = "给我画个猫咪") String message) {
    ImageResponse response = imageModel.call(
            new ImagePrompt(message,
                    DashScopeImageOptions.builder()
                            .model("qwen-image-3.0")
                            .n(1)
                            .size("1024*1024")
                            .build())
    );

    ImageGeneration result = response.getResult();
    if (result == null || result.getOutput() == null) {
        return "<html><body><p>图片生成失败，模型未返回结果。</p></body></html>";
    }

    Image output = result.getOutput();
    if (output.getUrl() != null && !output.getUrl().isBlank()) {
        String url = HtmlUtils.htmlEscape(output.getUrl());
        return "<html><body><p>生成成功</p><img src=\"" + url
                + "\" alt=\"generated\" style=\"max-width:100%;\"/></body></html>";
    }
    if (output.getB64Json() != null && !output.getB64Json().isBlank()) {
        return "<html><body><p>生成成功</p><img src=\"data:image/png;base64,"
                + output.getB64Json()
                + "\" alt=\"generated\" style=\"max-width:100%;\"/></body></html>";
    }
    return "<html><body><p>图片生成结果为空，未拿到 URL 或 Base64。</p></body></html>";
}
```

### 步骤 5：验证

重启应用后访问：

```text
http://localhost:9090/ai/bailian/text2img
http://localhost:9090/ai/bailian/text2img?message=给我画个猫咪
```

成功时页面会直接显示图片。生成通常需要几十秒，等待期间浏览器会一直转圈，这是同步调用的正常现象。

## 效果截图

访问 `/ai/bailian/text2img?message=给我画个猫咪` 后，页面直接展示生成结果：

![百炼文生图页面效果](images/07-text2img.png)

下面是同一次请求生成的原图：

![qwen-image-3.0 生成的猫咪图](images/07-text2img-cat.png)

## 排错说明

| 现象 | 原因 | 处理 |
| --- | --- | --- |
| 页面空白、Content-Length 为 0 | 只取了 Base64，实际返回的是 URL | 先读 `getUrl()` |
| 启动后找不到 ImageModel | 未引入 starter，或 image 模型未设为 dashscope | 检查 pom 和 `spring.ai.model.image` |
| 401 / Key 无效 | yaml 没有把 `DASHSCOPE_API_KEY` 映射到 `spring.ai.dashscope.api-key` | 按步骤 2 补配置 |
| 配置写在 `application-multi-model.yaml` 却不生效 | 默认 profile 是 `multi`，这份文件不会加载 | 把配置同步到 `application.yaml` |

综上，百炼文生图已经可以在浏览器里直接出图。下一篇继续接文生音频。

有问题可以联系我：code_captain@163.com
