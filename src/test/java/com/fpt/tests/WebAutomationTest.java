package com.fpt.tests;

import java.time.Duration;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.AfterClass;
import org.testng.annotations.AfterSuite;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.BeforeSuite;
import org.testng.annotations.Test;

import com.fpt.pages.WebPortalPage;
import com.fpt.web.MiniWebServer;

public class WebAutomationTest {
    private WebDriver driver;
    private WebDriverWait wait;
    private WebPortalPage portalPage;
    private final String baseUrl = "http://localhost:8080";

    @BeforeSuite(alwaysRun = true)
    public void startWebServer() throws Exception {
        MiniWebServer.startServer();
    }

    @AfterSuite(alwaysRun = true)
    public void stopWebServer() {
        MiniWebServer.stopServer();
    }

    @BeforeClass(alwaysRun = true)
    public void initBrowser() {
        boolean isHeadless = "true".equalsIgnoreCase(System.getenv("CI"))
                || "true".equalsIgnoreCase(System.getProperty("headless"));

        try {
            ChromeOptions chromeOptions = new ChromeOptions();
            chromeOptions.addArguments("--remote-allow-origins=*");
            chromeOptions.addArguments("--no-sandbox");
            chromeOptions.addArguments("--disable-dev-shm-usage");
            chromeOptions.addArguments("--disable-gpu");
            chromeOptions.addArguments("--window-size=1920,1080");
            if (isHeadless) {
                chromeOptions.addArguments("--headless=new");
            }
            driver = new ChromeDriver(chromeOptions);
        } catch (Exception e) {
            EdgeOptions edgeOptions = new EdgeOptions();
            edgeOptions.addArguments("--remote-allow-origins=*");
            edgeOptions.addArguments("--window-size=1920,1080");
            if (isHeadless) {
                edgeOptions.addArguments("--headless=new");
            }
            driver = new EdgeDriver(edgeOptions);
        }

        if (!isHeadless) {
            driver.manage().window().maximize();
        }
        wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        portalPage = new WebPortalPage(driver);
    }

    @BeforeMethod(alwaysRun = true)
    public void clearSessionState() {
        if (driver != null) {
            driver.manage().deleteAllCookies();
        }
    }

    @Test(priority = 1, groups = {"smoke", "auth"})
    public void testUserRegistration() {
        driver.get(baseUrl + "/register");
        portalPage.enterAuthCredentials("cuong_sd2001@fpt.edu.vn", "123456");

        // Chờ trình duyệt hoàn tất chuyển hướng sang /login
        boolean redirected = wait.until(ExpectedConditions.urlContains("/login"));
        Assert.assertTrue(redirected,
                "TC04 Fail: Đăng ký xong không chuyển hướng về /login. URL hiện tại: " + driver.getCurrentUrl());
    }

    @Test(priority = 2, groups = {"smoke", "auth"})
    public void testUserLogin() {
        driver.get(baseUrl + "/login");
        // Dùng tài khoản mặc định của hệ thống để đảm bảo tính độc lập của Test Case
        portalPage.enterAuthCredentials("admin@fpt.edu.vn", "123456");

        // Chờ trình duyệt hoàn tất chuyển hướng sang /dashboard
        boolean redirected = wait.until(ExpectedConditions.urlContains("/dashboard"));
        Assert.assertTrue(redirected,
                "TC05 Fail: Đăng nhập hợp lệ nhưng không vào được /dashboard. URL hiện tại: " + driver.getCurrentUrl());
    }

    @Test(priority = 3, groups = {"smoke", "crud"})
    public void testCrudServiceItem() {
        driver.get(baseUrl + "/admin/services");

        // 1. Create (TC07)
        portalPage.saveItem("Gói VIP 01", "50000");
        Assert.assertTrue(driver.getPageSource().contains("Gói VIP 01"), "TC07 Fail: Thêm mới thất bại.");

        // 2. Update (TC09)
        portalPage.clickEditFirstItem();
        portalPage.saveItem("Gói VIP Pro", "75000");
        Assert.assertTrue(driver.getPageSource().contains("Gói VIP Pro"), "TC09 Fail: Cập nhật thất bại.");

        // 3. Delete (TC10)
        portalPage.clickDeleteFirstItem();
        Assert.assertFalse(driver.getPageSource().contains("Gói VIP Pro"), "TC10 Fail: Xóa bản ghi thất bại.");
    }

    @AfterClass(alwaysRun = true)
    public void closeBrowser() {
        if (driver != null) {
            driver.quit();
        }
    }
}