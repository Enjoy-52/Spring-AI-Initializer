---
title: "【一】Spring AI 实战入门：项目搭建与环境准备"
author: CodeCaptain
tags: Spring AI,Spring Boot,Java,环境变量
summary: 从 Spring Boot 脚手架到环境变量配置，整理 TestSpringAI 在 2026-12-16 的起步步骤，说明 Spring AI 2.x 地址必须带 /v1。
series: Spring AI 实战
series_index: https://github.com/Enjoy-52/Spring-AI-Initializer/tree/main/docs
published: 2026-12-16
updated: 2026-12-22
---

# 【一】Spring AI 实战入门：项目搭建与环境准备

> **作者**：CodeCaptain  
> **系列**：[Spring AI 实战](https://github.com/Enjoy-52/Spring-AI-Initializer/tree/main/docs) · 第 1 篇  
> **阅读对象**：Java / Spring Boot 开发者  
> **摘要**：从 Spring Boot 脚手架到环境变量配置，整理 TestSpringAI 在 2026-12-16 的起步步骤，说明 Spring AI 2.x 地址必须带 /v1。

---

## 背景

有一些同学刚接触 Spring AI，第一件事往往卡在工程怎么建、依赖怎么选、密钥怎么放。这几天正好把 `TestSpringAI` 从脚手架搭起来，现把 2026-12-16 当天的操作步骤整理出来，希望能对需要起步的同学有所帮助，有误之处敬请指正。

本篇对应样例加入时间：**2026-12-16 11:00**。工程创建文件如下：

- `pom.xml`
- `src/main/resources/application.yaml`
- `TestSpringAiApplication.java`

源码仓库：[Spring-AI-Initializer](https://github.com/Enjoy-52/Spring-AI-Initializer)

## 工作流程

整体思路：先用 Spring Initializr 生成 Spring Boot 工程，再补 Spring AI 依赖，最后把密钥放到系统环境变量里，由 yaml 引用。

1. 创建 Maven + Java 17 + Spring Boot 工程；
2. 引入 `spring-ai-starter-model-openai`；
3. 配置端口、应用名和 OpenAI 占位项；
4. 在 Windows 中配置环境变量并重启 IDEA / 终端；
5. 启动应用，确认 Tomcat 监听成功。

## 开发工具

| 工具 / 依赖 | 版本 | 备注 |
| --- | --- | --- |
| JDK | 17 | 工程 `java.version=17` |
| Spring Boot | 4.2.0 | parent |
| Spring AI | 2.1.0 | BOM 管理 |
| Maven Wrapper | 工程自带 | Windows 使用 `mvnw.cmd` |
| 服务端口 | 9090 | `server.port` |

## 问题

刚起步时，常见问题主要有这几类：

1. `${OPENAI_URL}` 应该填哪个地址；
2. 系统环境变量已经配了，yaml 里怎么引用；
3. 应用启动失败，日志提示 URI 非法或变量未解析；
4. 新配置的环境变量，当前 IDEA 进程读不到。

## Spring AI 2.x 地址说明

极其重要：Spring AI 2.x 使用 openai-java SDK，`base-url` 需要带 `/v1`。

官方对话地址：

```text
https://api.openai.com/v1
```

通义千问走 OpenAI 兼容接口时，地址是：

```text
https://dashscope.aliyuncs.com/compatible-mode/v1
```

不要把对话兼容地址和百炼原生图片、语音地址混用。图片、语音走的是百炼原生接口。

## 操作步骤

### 步骤 1：创建工程

1. 打开 [start.spring.io](https://start.spring.io)；
2. 选择 Maven、Java 17、Spring Boot 4.2.0；
3. 依赖先选 Spring Web；
4. 生成后解压到本地目录。

本工程包名写成了 `mt.testspingai`，目录实际在 `src/main/java/com/mt/testspingai`。启动类用了：

```java
@SpringBootApplication(scanBasePackages = "mt.testspingai")
```

这样控制器和配置类才能被扫描到。后面如果出现 `/ai/chat` 404，先核对本项和 `@RestController`。

### 步骤 2：补 Spring AI 依赖

在 `pom.xml` 中加入：

```xml
<properties>
    <java.version>17</java.version>
    <spring-ai.version>2.1.0</spring-ai.version>
</properties>

<dependency>
    <groupId>org.springframework.ai</groupId>
    <artifactId>spring-ai-starter-model-openai</artifactId>
</dependency>

<dependencyManagement>
    <dependencies>
        <dependency>
            <groupId>org.springframework.ai</groupId>
            <artifactId>spring-ai-bom</artifactId>
            <version>${spring-ai.version}</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
    </dependencies>
</dependencyManagement>
```

### 步骤 3：配置环境变量

Windows 下建议配到当前用户或系统变量。PowerShell 示例：

```powershell
[Environment]::SetEnvironmentVariable('OPENAI_KEY', '你的OpenAI密钥', 'User')
[Environment]::SetEnvironmentVariable('DASHSCOPE_API_KEY', '你的百炼密钥', 'User')
```

配完后需要重启 IDEA / 终端。查看是否生效：

```powershell
[Environment]::GetEnvironmentVariable('OPENAI_KEY', 'User')
[Environment]::GetEnvironmentVariable('DASHSCOPE_API_KEY', 'Machine')
```

yaml 中这样引用：

```yaml
spring:
  ai:
    openai:
      api-key: ${OPENAI_KEY:sk-placeholder}
      base-url: https://api.openai.com/v1
```

`${OPENAI_KEY:sk-placeholder}` 表示：有环境变量就用环境变量，没有就用占位符，避免启动时直接失败。真正调用模型时，仍要换成有效密钥。

### 步骤 4：启动并确认

在工程根目录执行：

```powershell
.\mvnw.cmd -DskipTests spring-boot:run
```

成功日志类似：

```text
Tomcat started on port 9090 (http)
Started TestSpringAiApplication
```

至此，工程已经能起来。下一篇开始补 ChatGPT 对话样例。

有问题可以评论区留言，或邮件联系：code_captain@163.com

**关于作者**

CodeCaptain/刘晔瑛，能源物联网产品公司技术副总/自由游戏全栈开发者。

技术特点：极客+极致用户体验师，技术布道师。

邮箱：code_captain@163.com | cavan.liu@mt-soft.com

GitHub：https://github.com/Enjoy-52/Spring-AI-Initializer

**版权声明**

本文为原创内容，转载请注明出处：[文章链接]

---

## 如何联系我

- **评论区留言**（推荐，便于其他读者共同学习）；
- **CSDN 博客**：[CodeCaptain](https://blog.csdn.net/mimica247706624)；
- **系列文章导航**：[Spring AI 实战](https://github.com/Enjoy-52/Spring-AI-Initializer/tree/main/docs)

---

**更新记录**：
- 首次发布：2026-12-16
- 最后修改：2026-12-22
