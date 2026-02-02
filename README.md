# Fault Tolerance với Resilience4J - Demo Project

## 📋 Tổng quan

Dự án này minh họa các **Fault Tolerance Patterns** sử dụng **Resilience4J** trong Spring Boot, bao gồm:

1. **Circuit Breaker** - Ngăn chặn cascade failures
2. **Retry** - Tự động retry khi có lỗi tạm thời
3. **Rate Limiter** - Giới hạn số lượng requests
4. **Bulkhead** - Giới hạn concurrent calls

## 🏗️ Kiến trúc

```
┌─────────────┐                    ┌─────────────┐
│  Service A  │ ──────────────────▶│  Service B  │
│  (Client)   │    HTTP Requests    │  (Server)   │
│             │◀──────────────────│             │
│ Port: 8081  │                    │ Port: 8082  │
└─────────────┘                    └─────────────┘
      │
      │ Protected by:
      ├─ Circuit Breaker
      ├─ Retry
      ├─ Rate Limiter
      └─ Bulkhead
```

**Service A**: Client service gọi đến Service B, có các cơ chế bảo vệ bằng Resilience4J

**Service B**: Server service đơn giản, có thể simulate các tình huống lỗi khác nhau

## 📦 Cấu trúc Project

```
minhchung/
├── service-a/              # Client service với Resilience4J
│   ├── src/
│   │   └── main/
│   │       ├── java/
│   │       │   └── com/example/servicea/
│   │       │       ├── ServiceAApplication.java
│   │       │       ├── controller/
│   │       │       │   └── DemoController.java
│   │       │       ├── service/
│   │       │       │   └── ServiceBClient.java
│   │       │       └── model/
│   │       │           └── Response.java
│   │       └── resources/
│   │           └── application.yml
│   └── pom.xml
│
├── service-b/              # Target service
│   ├── src/
│   │   └── main/
│   │       ├── java/
│   │       │   └── com/example/serviceb/
│   │       │       ├── ServiceBApplication.java
│   │       │       ├── controller/
│   │       │       │   └── DataController.java
│   │       │       └── model/
│   │       │           └── Response.java
│   │       └── resources/
│   │           └── application.yml
│   └── pom.xml
│
└── README.md               # File này
```

## ⚙️ Yêu cầu hệ thống

- **Java**: 17 trở lên
- **Maven**: 3.6+
- **IDE**: IntelliJ IDEA, Eclipse, hoặc VS Code

## 🚀 Hướng dẫn chạy

### 1. Build cả 2 services

```bash
# Build Service A
cd service-a
mvn clean package

# Build Service B
cd ../service-b
mvn clean package
```

### 2. Chạy Service B (chạy trước)

```bash
cd service-b
mvn spring-boot:run
```

Hoặc:
```bash
java -jar target/service-b-1.0.0.jar
```

Service B sẽ chạy tại: http://localhost:8082

### 3. Chạy Service A

Mở terminal mới:

```bash
cd service-a
mvn spring-boot:run
```

Hoặc:
```bash
java -jar target/service-a-1.0.0.jar
```

Service A sẽ chạy tại: http://localhost:8081

## 🧪 Test các Fault Tolerance Patterns

### 1. Circuit Breaker Pattern

**Mục đích**: Ngăn chặn cascade failures bằng cách "ngắt mạch" khi service đích fail quá nhiều.

**Cấu hình**:
- Sliding window: 10 requests
- Failure rate threshold: 50%
- Wait duration in open state: 10 giây
- Minimum calls: 5

**Test**:

```bash
# Gọi endpoint với Circuit Breaker
curl http://localhost:8081/api/circuit-breaker
```

**Các trạng thái Circuit Breaker**:
- 🟢 **CLOSED**: Hoạt động bình thường
- 🔴 **OPEN**: Circuit đã mở, không gọi service B nữa (fallback ngay)
- 🟡 **HALF_OPEN**: Thử gọi lại một vài requests để kiểm tra

**Simulate failure**:
```bash
# Tắt Service B hoặc gọi endpoint unreliable
curl http://localhost:8082/api/data-unreliable
```

**Kiểm tra trạng thái**:
```bash
curl http://localhost:8081/actuator/circuitbreakers
```

### 2. Retry Pattern

**Mục đích**: Tự động retry khi gặp lỗi tạm thời (transient errors).

**Cấu hình**:
- Max attempts: 3 lần
- Wait duration: 1 giây
- Exponential backoff: x2 mỗi lần (1s → 2s → 4s)

**Test**:

```bash
# Gọi endpoint với Retry
curl http://localhost:8081/api/retry
```

**Simulate transient failure** (Service B sẽ fail 2 lần đầu, success lần thứ 3):
```bash
# Reset counter trước
curl http://localhost:8082/api/reset

# Gọi endpoint flaky
curl http://localhost:8082/api/data-flaky
```

### 3. Rate Limiter Pattern

**Mục đích**: Giới hạn số lượng requests trong một khoảng thời gian.

**Cấu hình**:
- Limit: 10 requests
- Refresh period: 1 giây
- Timeout: 500ms

**Test**:

```bash
# Gọi nhanh liên tiếp 15 lần
for i in {1..15}; do 
  curl http://localhost:8081/api/rate-limiter
  echo ""
done
```

Kết quả: Requests từ 11-15 sẽ bị reject hoặc fallback.

**Kiểm tra metrics**:
```bash
curl http://localhost:8081/actuator/ratelimiters
```

### 4. Bulkhead Pattern

**Mục đích**: Giới hạn số lượng concurrent calls để tránh resource exhaustion.

**Cấu hình**:
- Max concurrent calls: 5
- Max wait duration: 1 giây

**Test**:

```bash
# Cần test bằng tool như Apache Bench hoặc script
# Gọi đồng thời 10 requests

# Windows PowerShell:
1..10 | ForEach-Object -Parallel {
  Invoke-WebRequest -Uri http://localhost:8081/api/bulkhead
} -ThrottleLimit 10

# Linux/Mac:
for i in {1..10}; do
  curl http://localhost:8081/api/bulkhead &
done
wait
```

Kết quả: Chỉ 5 requests được xử lý đồng thời, các requests còn lại sẽ chờ hoặc fallback.

### 5. Kết hợp tất cả Patterns

**Test**:

```bash
# Endpoint được bảo vệ bởi tất cả patterns
curl http://localhost:8081/api/all-patterns
```

Thứ tự áp dụng: **Retry → Circuit Breaker → Rate Limiter → Bulkhead**

## 📊 Monitoring

### Health Checks

```bash
# Service A health
curl http://localhost:8081/actuator/health

# Service B health
curl http://localhost:8082/api/health
```

### Metrics

```bash
# Tất cả metrics
curl http://localhost:8081/actuator/metrics

# Circuit Breaker state
curl http://localhost:8081/actuator/circuitbreakers

# Rate Limiter state
curl http://localhost:8081/actuator/ratelimiters
```

### Endpoints của Service B

```bash
# Normal endpoint
curl http://localhost:8082/api/data

# Flaky endpoint (fail 2/3 lần)
curl http://localhost:8082/api/data-flaky

# Unreliable endpoint (80% failure rate)
curl http://localhost:8082/api/data-unreliable

# Slow endpoint (3s delay)
curl http://localhost:8082/api/data-slow

# Force failure
curl "http://localhost:8082/api/data?fail=true"

# Add delay
curl "http://localhost:8082/api/data?delay=2000"

# Reset counter
curl http://localhost:8082/api/reset
```

## 📚 Chi tiết các Patterns

### Circuit Breaker

**Khi nào sử dụng**:
- Service đích có thể down hoặc quá tải
- Muốn ngăn chặn cascade failures
- Cần fail fast thay vì chờ timeout

**Cách hoạt động**:
1. **CLOSED state**: Requests được gửi bình thường
2. Nếu failure rate > 50% trong 10 requests → chuyển sang **OPEN state**
3. **OPEN state**: Tất cả requests bị reject ngay (fallback), không gọi service B
4. Sau 10 giây → chuyển sang **HALF_OPEN state**
5. **HALF_OPEN state**: Cho phép 3 requests thử
   - Nếu thành công → quay về **CLOSED**
   - Nếu thất bại → quay về **OPEN**

### Retry

**Khi nào sử dụng**:
- Lỗi tạm thời (network glitch, temporary unavailability)
- Service đích không ổn định
- Idempotent operations (safe to retry)

**Cách hoạt động**:
1. Request lần 1 fail → đợi 1 giây → retry
2. Request lần 2 fail → đợi 2 giây → retry
3. Request lần 3 fail → fallback

**Lưu ý**: Không nên dùng cho non-idempotent operations (POST, DELETE).

### Rate Limiter

**Khi nào sử dụng**:
- Bảo vệ service khỏi bị overload
- Implement API throttling
- Fair usage policies

**Cách hoạt động**:
- Cho phép tối đa 10 requests mỗi giây
- Request thứ 11 trong cùng 1 giây sẽ bị reject hoặc chờ
- Counter reset mỗi giây

### Bulkhead

**Khi nào sử dụng**:
- Giới hạn tài nguyên cho từng client/service
- Ngăn chặn một service chiếm hết threads
- Isolation giữa các dependencies

**Cách hoạt động**:
- Tối đa 5 concurrent calls đến Service B
- Call thứ 6 sẽ phải chờ (max 1 giây) hoặc fallback
- Giống như "phân vùng" tàu Titanic

## 🔍 Code quan trọng

### Service A - ServiceBClient.java

```java
@CircuitBreaker(name = "serviceB", fallbackMethod = "circuitBreakerFallback")
public Response callWithCircuitBreaker() {
    return restTemplate.getForObject(serviceBUrl + "/api/data", Response.class);
}

@Retry(name = "serviceB", fallbackMethod = "retryFallback")
public Response callWithRetry() {
    return restTemplate.getForObject(serviceBUrl + "/api/data", Response.class);
}

@RateLimiter(name = "serviceB", fallbackMethod = "rateLimiterFallback")
public Response callWithRateLimiter() {
    return restTemplate.getForObject(serviceBUrl + "/api/data", Response.class);
}

@Bulkhead(name = "serviceB", fallbackMethod = "bulkheadFallback")
public Response callWithBulkhead() {
    return restTemplate.getForObject(serviceBUrl + "/api/data", Response.class);
}
```

### Cấu hình - application.yml

```yaml
resilience4j:
  circuitbreaker:
    instances:
      serviceB:
        slidingWindowSize: 10
        failureRateThreshold: 50
        waitDurationInOpenState: 10s
  
  retry:
    instances:
      serviceB:
        maxAttempts: 3
        waitDuration: 1s
        enableExponentialBackoff: true
  
  ratelimiter:
    instances:
      serviceB:
        limitForPeriod: 10
        limitRefreshPeriod: 1s
  
  bulkhead:
    instances:
      serviceB:
        maxConcurrentCalls: 5
```

## 🎯 Kịch bản test chi tiết

### Kịch bản 1: Circuit Breaker

1. Chạy cả 2 services
2. Gọi `http://localhost:8081/api/circuit-breaker` → Success ✅
3. Tắt Service B
4. Gọi liên tiếp 10 lần → Circuit Breaker mở 🔴
5. Kiểm tra `http://localhost:8081/actuator/circuitbreakers` → state: OPEN
6. Tiếp tục gọi → Fallback ngay, không wait timeout
7. Bật lại Service B
8. Đợi 10 giây → Circuit chuyển sang HALF_OPEN
9. Gọi lại → Success → Circuit CLOSED ✅

### Kịch bản 2: Retry

1. Reset counter: `curl http://localhost:8082/api/reset`
2. Gọi endpoint flaky (fail 2 lần đầu):
   ```bash
   curl http://localhost:8082/api/data-flaky
   ```
3. Quan sát logs Service A → retry 2 lần
4. Lần thứ 3 success ✅

### Kịch bản 3: Rate Limiter

1. Gọi nhanh 15 requests trong 1 giây
2. 10 requests đầu: Success ✅
3. 5 requests cuối: Rate limit exceeded ❌
4. Đợi 1 giây
5. Gọi lại → Success ✅

### Kịch bản 4: Bulkhead

1. Gọi endpoint slow (3 giây) đồng thời 10 lần
2. 5 requests đầu: Processing ⏳
3. 5 requests còn lại: Bulkhead full, fallback ngay ❌
4. Sau 3 giây, 5 requests đầu hoàn thành ✅

## 🛠️ Troubleshooting

### Service không start

```bash
# Kiểm tra port đã được sử dụng chưa
netstat -ano | findstr :8081
netstat -ano | findstr :8082

# Kill process nếu cần
taskkill /PID <PID> /F
```

### Connection refused

- Đảm bảo Service B đã chạy trước Service A
- Kiểm tra firewall settings
- Verify URL trong application.yml

### Circuit Breaker không hoạt động

- Cần tối thiểu 5 requests để Circuit Breaker evaluate
- Check logs để xem exceptions có được record không
- Verify configuration trong application.yml

## 📖 Tài liệu tham khảo

- [Resilience4J Official Documentation](https://resilience4j.readme.io/)
- [Spring Boot Resilience4J Guide](https://docs.spring.io/spring-cloud-circuitbreaker/docs/current/reference/html/)
- [Circuit Breaker Pattern - Martin Fowler](https://martinfowler.com/bliki/CircuitBreaker.html)

## 👨‍💻 Tác giả

Demo project cho môn Kiến trúc Phần mềm

## 📝 License

This project is for educational purposes only.
