package com.fpt.unit;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.fpt.web.WebController;

@Tag("smoke")
public class AuthControllerUnitTest {
    private WebController controller;

    @BeforeEach
    public void init() {
        controller = new WebController();
    }

    @Test
    @DisplayName("TC01: Đăng ký hợp lệ với Email chuẩn và Mật khẩu >= 6 ký tự")
    public void testRegisterValid() {
        assertTrue(controller.isValidRegistration("cuong@fpt.edu.vn", "123456"));
    }

    @Test
    @DisplayName("TC02: Đăng ký thất bại khi mật khẩu chỉ có 5 ký tự (Giá trị biên)")
    public void testRegisterBoundaryShortPassword() {
        assertFalse(controller.isValidRegistration("cuong@fpt.edu.vn", "12345"));
    }

    @Test
    @DisplayName("TC03: Đăng ký thất bại khi Email thiếu ký tự @")
    public void testRegisterInvalidEmail() {
        assertFalse(controller.isValidRegistration("cuongfpt.edu.vn", "123456"));
    }

    @Test
    @DisplayName("TC08: Chặn lưu dịch vụ khi giá bằng 0 (Giá trị biên)")
    public void testServicePriceZeroBoundary() {
        assertFalse(controller.isValidService("Gói Test", 0));
    }
}