package vn.iotstar;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import vn.iotstar.service.CloudinaryService;
import vn.iotstar.service.CloudinaryUploadResult;
import vn.iotstar.service.EmailService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ShopIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EmailService emailService;

    @MockitoBean
    private CloudinaryService cloudinaryService;

    @Test
    void homeDashboardDisplaysCounts() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Dashboard")))
                .andExpect(content().string(containsString("Total Users")))
                .andExpect(content().string(containsString("Total Products")));
    }

    @Test
    void registerVerifyOtpAndLoginFlow() throws Exception {
        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("username", "newuser")
                        .param("email", "newuser@example.com")
                        .param("fullName", "New User")
                        .param("password", "secret123")
                        .param("confirmPassword", "secret123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/verify-otp?email=newuser@example.com"));

        ArgumentCaptor<String> otpCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendOtp(eq("newuser@example.com"), otpCaptor.capture(), any());
        String otp = otpCaptor.getValue();
        assertThat(otp).matches("\\d{6}");

        mockMvc.perform(post("/verify-otp")
                        .with(csrf())
                        .param("email", "newuser@example.com")
                        .param("otp", otp))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("username", "newuser@example.com")
                        .param("password", "secret123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));
    }

    @Test
    void forgotAndResetPasswordFlow() throws Exception {
        mockMvc.perform(post("/forgot-password")
                        .with(csrf())
                        .param("email", "user01@gmail.com"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/reset-password"));

        ArgumentCaptor<String> otpCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendOtp(eq("user01@gmail.com"), otpCaptor.capture(), any());
        String otp = otpCaptor.getValue();

        mockMvc.perform(post("/reset-password")
                        .with(csrf())
                        .param("email", "user01@gmail.com")
                        .param("otp", otp)
                        .param("password", "newpass123")
                        .param("confirmPassword", "newpass123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("username", "user01")
                        .param("password", "newpass123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));
    }

    @Test
    void adminCanManageUsersAndProductsWithCloudinary() throws Exception {
        when(cloudinaryService.upload(any())).thenReturn(
                new CloudinaryUploadResult("https://res.cloudinary.com/demo/image/upload/p1.png", "shop/products/p1")
        );

        MvcResult loginResult = mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("username", "admin")
                        .param("password", "123456"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"))
                .andReturn();

        MockHttpSession adminSession = (MockHttpSession) loginResult.getRequest().getSession(false);

        mockMvc.perform(get("/users").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Quản lý Users")));

        mockMvc.perform(post("/users/create")
                        .session(adminSession)
                        .with(csrf())
                        .param("username", "staff01")
                        .param("email", "staff01@hcmute.edu.vn")
                        .param("fullName", "Staff One")
                        .param("roleName", "ROLE_USER")
                        .param("enabled", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/users"));

        MockMultipartFile imageFile = new MockMultipartFile(
                "image", "phone.png", "image/png", new byte[]{1, 2, 3}
        );

        mockMvc.perform(multipart("/products/create")
                        .file(imageFile)
                        .session(adminSession)
                        .with(csrf())
                        .param("name", "Dien thoai Oppo A95")
                        .param("description", "Smartphone chinh hang")
                        .param("price", "6500000.00"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/products"));

        mockMvc.perform(get("/products").param("keyword", "Oppo").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Dien thoai Oppo A95")))
                .andExpect(content().string(containsString("https://res.cloudinary.com/demo/image/upload/p1.png")));
    }
}
