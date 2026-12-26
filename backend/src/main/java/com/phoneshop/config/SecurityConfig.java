package com.phoneshop.config;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import jakarta.servlet.DispatcherType;

/**
 * Cấu hình bảo mật hệ thống TechVina.
 *
 * Hỗ trợ xác thực JWT Local và AWS Cognito.
 * Chuẩn hóa phản hồi lỗi 401 và 403.
 */
@Configuration
public class SecurityConfig {

    private final ObjectProvider<JwtAuthenticationFilter>
            jwtAuthenticationFilterProvider;

    private final RestAuthenticationEntryPoint
            authenticationEntryPoint;

    private final RestAccessDeniedHandler
            accessDeniedHandler;

    @Value("${app.auth.mode:cognito}")
    private String authMode;

    /**
     * Constructor Injection.
     */
    public SecurityConfig(
            ObjectProvider<JwtAuthenticationFilter>
                    jwtAuthenticationFilterProvider,
            RestAuthenticationEntryPoint authenticationEntryPoint,
            RestAccessDeniedHandler accessDeniedHandler) {

        this.jwtAuthenticationFilterProvider =
                jwtAuthenticationFilterProvider;

        this.authenticationEntryPoint =
                authenticationEntryPoint;

        this.accessDeniedHandler =
                accessDeniedHandler;
    }

    // ================= SECURITY FILTER CHAIN =================

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            ObjectProvider<JwtAuthenticationConverter>
                    cognitoConverterProvider) throws Exception {

        boolean localMode =
                "local".equalsIgnoreCase(authMode);

        boolean cognitoMode =
                "cognito".equalsIgnoreCase(authMode);

        if (!localMode && !cognitoMode) {

            throw new IllegalStateException(
                    "Chế độ xác thực không hợp lệ: " + authMode);
        }

        // ================= CẤU HÌNH CHUNG =================

        http
                .csrf(AbstractHttpConfigurer::disable)

                .cors(Customizer.withDefaults())

                .formLogin(AbstractHttpConfigurer::disable)

                .httpBasic(AbstractHttpConfigurer::disable)

                .logout(AbstractHttpConfigurer::disable)

                .sessionManagement(session -> session
                        .sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS))

                .exceptionHandling(exception -> exception

                        .authenticationEntryPoint(
                                authenticationEntryPoint)

                        .accessDeniedHandler(
                                accessDeniedHandler));

        // ================= PHÂN QUYỀN API =================

        http.authorizeHttpRequests(auth -> {

            // Cho phép Spring xử lý lỗi nội bộ
            auth.dispatcherTypeMatchers(DispatcherType.ERROR)
                    .permitAll();

            auth.requestMatchers(HttpMethod.POST, "/api/gio-hang/bao-gia").permitAll();

            auth.requestMatchers(HttpMethod.POST, "/api/webhooks/sepay").permitAll();
            auth.requestMatchers("/api/thanh-toan/**").hasRole(RoleConfig.CUSTOMER);
            // ================= HEALTH CHECK =================

            auth.requestMatchers(
                    HttpMethod.GET,
                    "/actuator/health")
                    .permitAll();

            // ================= XÁC THỰC LOCAL =================

            if (localMode) {

                auth.requestMatchers(
                        HttpMethod.POST,
                        "/api/auth/register",
                        "/api/auth/login",
                        "/api/auth/refresh",
                        "/api/auth/logout")
                        .permitAll();
            }

            // Chặn API xác thực nội bộ khi sử dụng Cognito
            auth.requestMatchers(
                    "/api/auth",
                    "/api/auth/**")
                    .denyAll();

            // ================= API CÔNG KHAI =================

            auth.requestMatchers(
                    HttpMethod.GET,
                    "/api/san-pham",
                    "/api/san-pham/danh-sach",
                    "/api/san-pham/ban-chay",
                    "/api/san-pham/moi",
                    "/api/san-pham/flash-sale",
                    "/api/hang/active",
                    "/api/hoi-dap/*",
                    "/api/danh-gia/anh/*",
                    "/api/danh-gia/*/thong-ke",
                    "/api/danh-gia/*",
                    "/api/san-pham/noi-bat",
                    "/api/san-pham/*/chi-tiet",
                    "/api/san-pham/*/phien-ban",
                    "/api/san-pham/*/phu-kien",
                    "/api/phien-ban/*/anh",
                    "/api/product-images/*",
                    "/api/danh-muc/active",
                    "/api/thong-so-ky-thuat/**")
                    .permitAll();

            // ================= LIÊN KẾT COGNITO =================

            if (cognitoMode) {

                // Kiểm tra tài khoản đang đăng nhập
                auth.requestMatchers(
                        HttpMethod.GET,
                        "/api/account-link/me")
                        .authenticated();

                // Liên kết tài khoản khách hàng với MySQL
                auth.requestMatchers(
                        HttpMethod.POST,
                        "/api/account-link/customer")
                        .hasRole(RoleConfig.CUSTOMER);
            }

            auth.requestMatchers(
                    "/api/account-link/**")
                    .denyAll();

            // ================= QUẢN LÝ DANH MỤC =================

            // Admin được xem cả danh mục đang bị ẩn
            auth.requestMatchers(
                    HttpMethod.GET,
                    "/api/danh-muc",
                    "/api/danh-muc/*")
                    .hasRole(RoleConfig.ADMIN);

            // Chặn các thao tác ghi trên API danh mục cũ
            auth.requestMatchers(
                    "/api/danh-muc",
                    "/api/danh-muc/**")
                    .denyAll();

            // ================= QUYỀN ADMIN =================

            auth.requestMatchers(
                    "/api/admin/**")
                    .hasRole(RoleConfig.ADMIN);

            // ================= QUYỀN ADMIN VÀ STAFF =================

            auth.requestMatchers(
                    "/api/nhan-vien/**")
                    .hasAnyRole(
                            RoleConfig.STAFF,
                            RoleConfig.ADMIN);

            // ================= QUYỀN KHÁCH HÀNG =================

            auth.requestMatchers(
                    "/api/khach-hang/**")
                    .hasAnyRole(
                            RoleConfig.CUSTOMER,
                            RoleConfig.ADMIN);

            // API đặt hàng và xem đơn hàng cá nhân
            auth.requestMatchers(
                    "/api/dia-chi", "/api/dia-chi/**",
                    "/api/don-hang",
                    "/api/don-hang/**")
                    .hasRole(RoleConfig.CUSTOMER);

            // ================= MẶC ĐỊNH =================

            // Chặn những API chưa được khai báo quyền
            auth.requestMatchers(HttpMethod.PUT, "/api/danh-gia/*", "/api/danh-gia/*/huu-ich").hasRole(RoleConfig.CUSTOMER);
            auth.requestMatchers(HttpMethod.POST, "/api/hoi-dap/*").hasRole(RoleConfig.CUSTOMER);
            auth.requestMatchers(HttpMethod.POST, "/api/hoi-dap/*/*/tra-loi")
                    .hasAnyRole(RoleConfig.CUSTOMER, RoleConfig.STAFF, RoleConfig.ADMIN);
            auth.anyRequest().denyAll();
        });

        // ================= JWT LOCAL =================

        if (localMode) {

            JwtAuthenticationFilter jwtAuthenticationFilter =
                    jwtAuthenticationFilterProvider.getObject();

            http.addFilterBefore(
                    jwtAuthenticationFilter,
                    UsernamePasswordAuthenticationFilter.class);
        }

        // ================= AWS COGNITO =================

        if (cognitoMode) {

            JwtAuthenticationConverter cognitoConverter =
                    cognitoConverterProvider.getObject();

            http.oauth2ResourceServer(oauth2 -> oauth2

                    .authenticationEntryPoint(
                            authenticationEntryPoint)

                    .accessDeniedHandler(
                            accessDeniedHandler)

                    .jwt(jwt -> jwt
                            .jwtAuthenticationConverter(
                                    cognitoConverter)));
        }

        return http.build();
    }

    // ================= ĐĂNG KÝ JWT FILTER =================

    /**
     * Chỉ đăng ký Filter khi sử dụng JWT Local.
     */
    @Bean
    @ConditionalOnProperty(
            name = "app.auth.mode",
            havingValue = "local",
            matchIfMissing = false)
    public FilterRegistrationBean<JwtAuthenticationFilter>
            jwtFilterRegistration(
                    JwtAuthenticationFilter jwtAuthenticationFilter) {

        FilterRegistrationBean<JwtAuthenticationFilter> registration =
                new FilterRegistrationBean<>(
                        jwtAuthenticationFilter);

        registration.setEnabled(false);

        return registration;
    }
}