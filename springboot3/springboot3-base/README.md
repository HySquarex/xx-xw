# springboot3 base

## 根据包名添加请求路径前缀

实现逻辑参见 `com.xx.springboot3base.config.WebConfig`。该类实现了 `WebMvcConfigurer`，在 `configurePathMatch(PathMatchConfigurer configurer)` 中为不同包下的 Controller 注册统一 URL 前缀规则。

这里要注意：`WebMvcConfigurer` 阶段只是**注册规则**，不会立刻扫描 Controller 并执行匹配；真正拿 Controller 类型执行 `Predicate<Class<?>>` 的时机，是后续 `RequestMappingHandlerMapping` 注册 Handler Method 的阶段。

Spring 官方提供的配置方式是 `PathMatchConfigurer#addPathPrefix(String, Predicate<Class<?>>)`：它会把指定前缀应用到匹配 Controller 类型的 `@RequestMapping` 方法上。如果一个 Controller 同时匹配多个前缀规则，则使用第一个匹配到的规则。

### 当前配置

`application.properties` 中配置了两组前缀规则：

```properties
web.admin-api.prefix=/admin-api
web.admin-api.controller=com.xx.springboot3base.controller.admin.**

web.app-api.prefix=/app-api
web.app-api.controller=com.xx.springboot3base.controller.app.**
```

含义如下：

- `prefix`：要添加到请求映射前面的 URL 前缀。
- `controller`：要匹配的 Controller 包名模式，当前代码使用 `AntPathMatcher(".")` 按包名匹配。

所以当前模块中的映射关系是：

- `controller.admin.AdminUserController`
  - `/user/list` → `/admin-api/user/list`
  - `/user/detail` → `/admin-api/user/detail`
- `controller.app.AppProductController`
  - `/product/list` → `/app-api/product/list`
  - `/product/detail` → `/app-api/product/detail`

### 核心代码

```java
private void configurePathMatch(PathMatchConfigurer configurer, WebProperties.Api api) {
    if (api.getPrefix() == null || api.getPrefix().isEmpty()) {
        return;
    }

    AntPathMatcher antPathMatcher = new AntPathMatcher(".");

    configurer.addPathPrefix(api.getPrefix(), clazz ->
        clazz.isAnnotationPresent(RestController.class)
            && antPathMatcher.match(api.getController(), clazz.getPackage().getName())
    );
}
```

这段代码注册了一条路径前缀规则：

1. `api.getPrefix()` 是要添加的 URL 前缀，例如 `/admin-api`。
2. `Predicate<Class<?>>` 用来判断某个 Controller 类型是否需要添加该前缀。
3. `clazz` 是 Controller 的 `Class<?>` 对象，例如 `AdminUserController.class`，不是 Controller Bean 实例，也不是请求对象。
4. 当前判断条件要求 Controller 类直接标注了 `@RestController`，并且类所在包名匹配配置的 `controller` 模式。
5. `configurePathMatch` 中先注册 `admin-api`，再注册 `app-api`；如果某个 Controller 同时命中两条规则，Spring 使用先注册的前缀。

### Spring MVC 中的执行时机

`WebMvcConfigurer` 是 Spring MVC 提供的配置回调接口。Spring MVC 初始化 MVC 配置时，会通过 `WebMvcConfigurerComposite` 调用所有 `WebMvcConfigurer` 的相关方法，其中包括 `configurePathMatch`。

本项目的 `WebConfig#configurePathMatch` 只是其中一个实现。更准确地说，不是 Spring MVC 直接“调用 WebConfig 做扫描”，而是：

```text
WebMvcConfigurer 阶段：注册 prefix + Predicate 规则
RequestMappingHandlerMapping 阶段：扫描 Controller 和方法，并执行 Predicate 判断是否补前缀
请求运行阶段：直接使用已经注册好的完整路径映射
```

完整过程可以理解为：

```text
应用启动
  ↓
Spring 创建 WebConfig Bean
  ↓
Spring MVC 创建 MVC 配置对象
  ↓
通过 WebMvcConfigurerComposite 调用所有 WebMvcConfigurer#configurePathMatch
  ↓
本项目的 WebConfig#configurePathMatch 调用 addPathPrefix
  ↓
PathMatchConfigurer 保存 prefix + Predicate 规则
  ↓
RequestMappingHandlerMapping 初始化 Handler Method
  ↓
遍历 Spring 容器中的 Bean，筛选 Handler 类型
  ↓
默认识别类上带有 @Controller 的 Bean；@RestController 因为组合了 @Controller，所以也会被识别
  ↓
扫描这些 Controller 中的 @RequestMapping、@GetMapping、@PostMapping 等方法
  ↓
组合类级别映射、方法级别映射和 path prefix
  ↓
对 Handler Method 所属的 Controller Class 执行 Predicate
  ↓
Predicate 匹配成功，则把对应 prefix 合并到 RequestMappingInfo
  ↓
注册最终完整路径到 HandlerMapping
  ↓
请求进入时，直接按已经注册好的完整路径查找处理方法
```

因此，`Predicate<Class<?>>` 的执行时机不是 `WebMvcConfigurer#configurePathMatch` 被调用时，而是 `RequestMappingHandlerMapping` 创建并注册 `RequestMappingInfo` 时。

如果一个 Controller 中有多个映射方法，Spring 可能会在处理多个 Handler Method 时多次用同一个 Controller `Class<?>` 执行 Predicate，所以不要把它理解成“每个 Controller 一定只执行一次”。但它一定不是每次 HTTP 请求都执行。




### 和 Controller 扫描的关系

Spring MVC 注册接口映射时，大致分两层：

1. 先从 Spring 容器的 Bean 中找 Handler 类型，默认主要依据类上是否存在 `@Controller`。
2. 再扫描这些 Handler 类型中的 `@RequestMapping`、`@GetMapping`、`@PostMapping` 等方法，生成 Handler Method 映射。

所以它不是单纯“扫描所有 `@RequestMapping` 方法”，也不是在 `WebMvcConfigurer` 阶段直接扫描 Controller。`WebMvcConfigurer` 负责把路径匹配配置准备好，`RequestMappingHandlerMapping` 才负责发现 Controller 方法并注册映射。

### 注意点

- 这不是修改 `server.servlet.context-path`，而是修改匹配 Controller 的请求映射路径。
- 前缀会和 Controller 类、方法上的 `@RequestMapping`、`@GetMapping` 等路径组合在一起。
- 当前实现只匹配直接标注 `@RestController` 的类；如果后续使用自定义组合注解，需要调整判断逻辑。
- 包名匹配依赖 `AntPathMatcher(".")`，所以 `com.xx.springboot3base.controller.admin.**` 可以匹配 `com.xx.springboot3base.controller.admin` 及其子包。
- `Predicate` 中应只做轻量级类型判断，不要放依赖请求上下文或外部状态的逻辑。

### 参考资料

- [Spring Framework Reference: MVC Config Path Matching](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-config/path-matching.html)
- [PathMatchConfigurer Javadoc](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/web/servlet/config/annotation/PathMatchConfigurer.html)
- [HandlerTypePredicate Javadoc](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/web/method/HandlerTypePredicate.html)register


### RequestMappingHandlerMapping的实现
继承关系大概是：
RequestMappingHandlerMapping                                                                                                                                                                                                                                                                                            
->extends RequestMappingInfoHandlerMapping                                                                                                                                                                                                                                                                              
-->extends AbstractHandlerMethodMapping<RequestMappingInfo>                                                                                                                                                                                                                                                            
--->extends AbstractHandlerMapping

RequestMappingHandlerMapping 启动时会把所有 Controller 的请求映射解析成 RequestMappingInfo -> HandlerMethod，注册到内部的 MappingRegistry 里。
具体的方法在父类中 AbstractHandlerMethodMapping#registerHandlerMethod

当请求进来时大致流程是：

HTTP 请求进入 DispatcherServlet                                                                                                                                                                                                                                                                                         
↓                                                                                                                                                                                                                                                                                                                   
DispatcherServlet 遍历 HandlerMapping                                                                                                                                                                                                                                                                                   
↓                                                                                                                                                                                                                                                                                                                     
RequestMappingHandlerMapping 根据当前请求路径、HTTP 方法、参数、header、content-type 等条件查找匹配的 RequestMappingInfo                                                                                                                                                                                                
↓                                                                                                                                                                                                                                                                                                                     
找到最佳匹配                                                                                                                                                                                                                                                                                                            
↓                                                                                                                                                                                                                                                                                                                     
返回对应 HandlerMethod                                                                                                                                                                                                                                                                                                  
↓                                                                                                                                                                                                                                                                                                                     
后续由 HandlerAdapter 调用 Controller 方法

所以不是一个简单的 Map<String, Method>，而是：

RequestMappingInfo -> HandlerMethod

其中 RequestMappingInfo 不只包含路径，还包含：

- URL path
- HTTP method，例如 GET / POST
- params 条件
- headers 条件
- consumes 条件
- produces 条件
- 自定义 condition


### 断点调试位置

断点位置：
```java
org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping#getMappingForMethod  
org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping#getPathPrefix
```