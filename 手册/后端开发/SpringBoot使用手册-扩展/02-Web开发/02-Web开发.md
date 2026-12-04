# Spring Boot 使用手册（扩展 · 卷二：Web 开发）

> 卷一跑通了第一个接口，这一卷把「做接口」的日常讲全：
> 收参数、返回结果、校验、异常、拦截器、文件上传、跨域。

---

## 目录

1. [接收参数](#1-接收参数)
2. [返回结果](#2-返回结果)
3. [参数校验](#3-参数校验)
4. [全局异常处理](#4-全局异常处理)
5. [拦截器](#5-拦截器)
6. [文件上传与下载](#6-文件上传与下载)
7. [跨域](#7-跨域)
8. [本卷小结与练习](#8-本卷小结与练习)

---

## 1. 接收参数

### 1.1 查询参数 `@RequestParam`

```java
// GET /api/ems?page=1&size=10
@GetMapping("/api/ems")
public List<Ems> list(@RequestParam(defaultValue = "1") int page,
                      @RequestParam(defaultValue = "10") int size) {
    return service.findPage(page, size);
}
```

### 1.2 路径参数 `@PathVariable`

```java
// GET /api/ems/5
@GetMapping("/api/ems/{id}")
public Ems findById(@PathVariable int id) {
    return service.findById(id);
}
```

### 1.3 JSON 请求体 `@RequestBody`

```java
// POST /api/ems  {"device":"sensor-01","temp":26.4}
@PostMapping("/api/ems")
public Ems create(@RequestBody Ems ems) {
    return service.save(ems);
}
```

### 1.4 请求头 `@RequestHeader`

```java
@GetMapping("/api/profile")
public String profile(@RequestHeader("Authorization") String token) {
    return "token=" + token;
}
```

### 1.5 表单参数

```java
@PostMapping("/login")
public String login(String username, String password) {
    return username;
}
```

参数名和方法参数名一致即可（不用注解）。

### 1.6 参数接收方式对照

| 位置 | 注解 | 例子 |
| --- | --- | --- |
| URL 查询串 | `@RequestParam` | `?id=1` |
| URL 路径 | `@PathVariable` | `/ems/1` |
| JSON body | `@RequestBody` | `{"id":1}` |
| 表单 | 无注解 / `@ModelAttribute` | `username=xx` |
| 请求头 | `@RequestHeader` | `Authorization` |

---

## 2. 返回结果

### 2.1 直接返回对象

```java
@GetMapping("/api/ems/{id}")
public Ems findById(@PathVariable int id) {
    return service.findById(id);      // 自动转 JSON
}
```

### 2.2 返回 ResponseEntity

需要控制状态码和响应头时：

```java
@PostMapping("/api/ems")
public ResponseEntity<Ems> create(@RequestBody Ems ems) {
    Ems saved = service.save(ems);
    return ResponseEntity.status(201).body(saved);
}
```

### 2.3 统一响应格式

```java
public class ApiResult<T> {
    private int code;
    private String msg;
    private T data;

    public static <T> ApiResult<T> ok(T data) {
        ApiResult<T> r = new ApiResult<>();
        r.code = 0;
        r.msg = "ok";
        r.data = data;
        return r;
    }

    public static <T> ApiResult<T> fail(String msg) {
        ApiResult<T> r = new ApiResult<>();
        r.code = 1;
        r.msg = msg;
        return r;
    }
}
```

```java
@GetMapping("/api/ems")
public ApiResult<List<Ems>> list() {
    return ApiResult.ok(service.findAll());
}
```

返回：

```json
{"code":0,"msg":"ok","data":[...]}
```

前端拿到 `code` 判断成功失败，比 HTTP 状态码更细。

---

## 3. 参数校验

### 3.1 加依赖

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-validation</artifactId>
</dependency>
```

### 3.2 实体加注解

```java
public class EmsForm {

    @NotBlank(message = "设备编号不能为空")
    @Size(max = 32)
    private String device;

    @NotNull(message = "温度不能为空")
    @DecimalMin(value = "-50", message = "温度过低")
    @DecimalMax(value = "100", message = "温度过高")
    private Double temp;
}
```

### 3.3 Controller 加 `@Valid`

```java
@PostMapping("/api/ems")
public ApiResult<Ems> create(@Valid @RequestBody EmsForm form) {
    return ApiResult.ok(service.save(form));
}
```

校验不通过抛 `MethodArgumentNotValidException`，默认返回 400。

### 3.4 常用校验注解

| 注解 | 作用 |
| --- | --- |
| `@NotNull` | 不能为 null |
| `@NotBlank` | 字符串非空且非空白 |
| `@NotEmpty` | 集合/字符串非空 |
| `@Size(min, max)` | 长度范围 |
| `@Min` / `@Max` | 数值范围 |
| `@DecimalMin` / `@DecimalMax` | 小数范围 |
| `@Email` | 邮箱格式 |
| `@Pattern(regexp)` | 正则 |
| `@Positive` | 正数 |

---

## 4. 全局异常处理

```java
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    /** 参数校验失败 */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ApiResult<Void> handleValid(MethodArgumentNotValidException e) {
        String msg = e.getBindingResult().getFieldErrors().stream()
                .map(err -> err.getField() + "：" + err.getDefaultMessage())
                .findFirst()
                .orElse("参数不合法");
        return ApiResult.fail(msg);
    }

    /** 业务异常 */
    @ExceptionHandler(BusinessException.class)
    public ApiResult<Void> handleBiz(BusinessException e) {
        return ApiResult.fail(e.getMessage());
    }

    /** 兜底 */
    @ExceptionHandler(Exception.class)
    public ApiResult<Void> handleAll(Exception e) {
        log.error("未处理异常", e);
        return ApiResult.fail("服务器繁忙");
    }
}
```

好处：

- 不在每个 Controller 里写 try/catch；
- 统一响应格式；
- 不把堆栈泄露给前端。

自定义业务异常：

```java
public class BusinessException extends RuntimeException {
    public BusinessException(String message) {
        super(message);
    }
}
```

---

## 5. 拦截器

登录校验、日志、权限都用它：

```java
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.servlet.HandlerInterceptor;

public class AuthInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request,
                             HttpServletResponse response,
                             Object handler) throws Exception {
        String token = request.getHeader("Authorization");
        if (token == null || token.isBlank()) {
            response.setStatus(401);
            response.getWriter().write("未登录");
            return false;      // 拦截
        }
        return true;           // 放行
    }

    @Override
    public void afterCompletion(HttpServletRequest request,
                                HttpServletResponse response,
                                Object handler, Exception ex) {
        // 请求结束清理
    }
}
```

注册：

```java
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new AuthInterceptor())
                .addPathPatterns("/api/**")
                .excludePathPatterns("/api/login", "/api/ping");
    }
}
```

| 方法 | 时机 |
| --- | --- |
| `preHandle` | Controller 之前 |
| `postHandle` | Controller 之后、渲染之前 |
| `afterCompletion` | 请求结束 |

---

## 6. 文件上传与下载

### 6.1 上传

```java
@PostMapping("/upload")
public String upload(@RequestParam("file") MultipartFile file) throws IOException {
    if (file.isEmpty()) {
        throw new BusinessException("文件为空");
    }
    String name = UUID.randomUUID() + "_" + file.getOriginalFilename();
    Path target = Path.of("/data/uploads", name);
    Files.createDirectories(target.getParent());
    file.transferTo(target);
    return name;
}
```

配置大小限制：

```yaml
spring:
  servlet:
    multipart:
      max-file-size: 10MB
      max-request-size: 20MB
```

### 6.2 下载

```java
@GetMapping("/download/{name}")
public ResponseEntity<Resource> download(@PathVariable String name) throws IOException {
    Path file = Path.of("/data/uploads", name).normalize();
    if (!file.startsWith("/data/uploads")) {
        throw new BusinessException("非法路径");
    }

    Resource resource = new FileSystemResource(file);
    return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION,
                    "attachment; filename=\"" + name + "\"")
            .contentType(MediaType.APPLICATION_OCTET_STREAM)
            .body(resource);
}
```

安全要点：文件名要校验，防路径穿越（见安全手册）。

---

## 7. 跨域

前后端分离时，浏览器会拦跨域请求：

```java
@Configuration
public class CorsConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins("http://localhost:5173")
                .allowedMethods("GET", "POST", "PUT", "DELETE")
                .allowedHeaders("*")
                .allowCredentials(true)
                .maxAge(3600);
    }
}
```

或者单接口：

```java
@CrossOrigin(origins = "http://localhost:5173")
@GetMapping("/api/ems")
public List<Ems> list() { ... }
```

注意：`allowCredentials(true)` 时不能用 `allowedOrigins("*")`，要写具体域名。

---

## 8. 本卷小结与练习

### 小结

| 主题 | 记住这一句 |
| --- | --- |
| 参数 | `@RequestParam`/`@PathVariable`/`@RequestBody` |
| 返回 | 对象自动转 JSON，`ResponseEntity` 控状态码 |
| 统一格式 | `ApiResult<T>` 包 code/msg/data |
| 校验 | `@Valid` + `@NotBlank` 等 |
| 异常 | `@RestControllerAdvice` 统一处理 |
| 拦截 | `HandlerInterceptor` + 注册 |
| 上传 | `MultipartFile`，校验大小和类型 |
| 跨域 | `CorsRegistry` 或 `@CrossOrigin` |

### 练习

1. 写一个带路径参数、查询参数、请求体的接口；
2. 用 `ApiResult` 统一返回格式；
3. 加 `@Valid` 校验一个表单，验证失败返回中文提示；
4. 写一个登录拦截器，`/api/**` 都要 token。

---
