# Bài 4: Thực hành cấu hình — Cài đặt Hybrid AI Runtime

Dưới đây là lời giải chi tiết và hoàn chỉnh cho phần cấu hình dự án Spring Boot sử dụng Spring AI, đáp ứng trọn vẹn yêu cầu chuyển đổi linh hoạt giữa Ollama local và OpenRouter cloud.

---

### 1. Cấu hình Gradle (`build.gradle`)

File `build.gradle` sử dụng **Spring AI BOM** để quản lý phiên bản tập trung và khai báo các starter cần thiết (`ollama` và `openai`):

```gradle
plugins {
    id 'java'
    id 'org.springframework.boot' version '3.3.4'
    id 'io.spring.dependency-management' version '1.1.6'
}

group = 'com.example'
version = '0.0.1-SNAPSHOT'

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(17)
    }
}

repositories {
    mavenCentral()
    // Khai báo repository Milestone/Snapshot nếu sử dụng bản Spring AI Milestone (ví dụ: M1, M2...)
    maven { url 'https://repo.spring.io/milestone' }
}

ext {
    set('springAiVersion', "1.0.0-M1")
}

dependencyManagement {
    imports {
        // Quản lý phiên bản tập trung của Spring AI qua BOM (Bill of Materials)
        mavenBom "org.springframework.ai:spring-ai-bom:${springAiVersion}"
    }
}

dependencies {
    // Spring Boot Web Starter
    implementation 'org.springframework.boot:spring-boot-starter-web'
    
    // 1. Spring AI Starter cho Ollama (Chạy Local)
    implementation 'org.springframework.ai:spring-ai-ollama-spring-boot-starter'
    
    // 2. Spring AI Starter cho OpenAI (Dùng tương thích với OpenRouter trên Cloud)
    implementation 'org.springframework.ai:spring-ai-openai-spring-boot-starter'
    
    // Test dependencies
    testImplementation 'org.springframework.boot:spring-boot-starter-test'
}

tasks.named('test') {
    useJUnitPlatform()
}
```

> **Ghi chú bổ sung (Native Gradle platform):** Nếu không dùng plugin `io.spring.dependency-management`, bạn cũng có thể khai báo trực tiếp qua `implementation platform("org.springframework.ai:spring-ai-bom:1.0.0-M1")` trong khối `dependencies`.

---

### 2. Nội dung các file Properties

#### **a. `application.properties` (Cấu hình mặc định)**
Đóng vai trò điều phối môi trường, thiết lập active profile mặc định là `local`:

```properties
# Tên ứng dụng
spring.application.name=hybrid-ai-runtime

# Kích hoạt profile mặc định khi khởi động
spring.profiles.active=local
```

---

#### **b. `application-local.properties` (Profile cho Ollama Local)**
Cấu hình kết nối tới Ollama chạy nội bộ trên máy cá nhân:

```properties
# Địa chỉ URL của dịch vụ Ollama local (mặc định cổng 11434)
spring.ai.ollama.base-url=http://localhost:11434

# Tên mô hình chạy local
spring.ai.ollama.chat.options.model=qwen2.5-coder:7b
```

---

#### **c. `application-cloud.properties` (Profile cho OpenRouter Cloud)**
Cấu hình kết nối tới OpenRouter qua chuẩn tương thích OpenAI API. API key được nạp từ biến môi trường `${OPENROUTER_API_KEY}` để đảm bảo bảo mật tuyệt đối:

```properties
# Base URL của OpenRouter (chuẩn tương thích OpenAI)
spring.ai.openai.base-url=https://openrouter.ai/api/v1

# API Key lấy động từ biến môi trường hệ thống (KHÔNG hard-code)
spring.ai.openai.api-key=${OPENROUTER_API_KEY}

# Chỉ định mô hình cloud chạy qua OpenRouter
spring.ai.openai.chat.options.model=google/gemini-2.5-flash
```

---

### 3. Cách chạy ứng dụng ở profile `cloud` từ dòng lệnh (CLI)

Để chuyển sang chạy ứng dụng ở môi trường Cloud kết nối với OpenRouter, ta cần thực hiện 2 bước:
1. Thiết lập biến môi trường chứa API Key (`OPENROUTER_API_KEY`).
2. Kích hoạt profile `cloud` (ghi đè cấu hình mặc định `local`).

#### **Cách 1: Sử dụng Gradle Wrapper (`bootRun`)**

*   **Trên Windows PowerShell:**
    ```powershell
    $env:OPENROUTER_API_KEY="sk-or-v1-your-actual-api-key"
    ./gradlew bootRun --args='--spring.profiles.active=cloud'
    ```

*   **Trên Linux / macOS / Git Bash:**
    ```bash
    export OPENROUTER_API_KEY="sk-or-v1-your-actual-api-key"
    ./gradlew bootRun --args='--spring.profiles.active=cloud'
    ```

*   **Trên Windows Command Prompt (CMD):**
    ```cmd
    set OPENROUTER_API_KEY=sk-or-v1-your-actual-api-key
    gradlew bootRun --args="--spring.profiles.active=cloud"
    ```

#### **Cách 2: Chạy file JAR đã đóng gói (Production)**

```bash
# Đóng gói ứng dụng
./gradlew build -x test

# Chạy với profile cloud
java -Dspring.profiles.active=cloud -jar build/libs/hybrid-ai-runtime-0.0.1-SNAPSHOT.jar
```

---

### 4. Lời giải thích cơ chế hoạt động

1. **Bảo mật API Key qua biến môi trường (`${OPENROUTER_API_KEY}`):**
   * Trong file `application-cloud.properties`, cú pháp `${OPENROUTER_API_KEY}` chỉ dẫn Spring Boot tự động tìm kiếm giá trị từ `Environment Variables` của hệ điều hành.
   * Khóa bí mật không bao giờ bị lưu cứng vào mã nguồn (tránh rủi ro bị lộ khi commit lên Git/GitHub công khai).

2. **Cơ chế ghi đè Profile của Spring Boot:**
   * Khi khởi chạy bình thường (`./gradlew bootRun`), Spring Boot đọc `spring.profiles.active=local` từ `application.properties` gốc và nạp `application-local.properties` (kết nối Ollama).
   * Khi truyền tham số dòng lệnh `--spring.profiles.active=cloud`, tham số này có độ ưu tiên cao hơn (theo thứ tự ưu tiên nạp cấu hình của Spring Boot), ghi đè profile `local` và kích hoạt `application-cloud.properties` (kết nối OpenRouter).
   * Nhờ đó, ứng dụng đạt được tính chất **Hybrid AI Runtime** hoàn toàn linh hoạt mà không cần phải can thiệp hay thay đổi mã nguồn Java.
