package com.fpt.tests;

import java.time.Duration;

import org.openqa.selenium.By;
import org.openqa.selenium.TimeoutException;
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
        boolean isCi = "true".equalsIgnoreCase(System.getenv("CI"));
        boolean isHeadless = isCi || "true".equalsIgnoreCase(System.getProperty("headless"));

        // Dùng driver trong cache trên máy Local để khởi động tức thì (tránh treo 300s dò mạng)
        if (!isCi) {
            System.setProperty("SE_OFFLINE", "true");
        }

        try {
            driver = createChromeDriver(isHeadless);
        } catch (Exception offlineEx) {
            System.clearProperty("SE_OFFLINE");
            try {
                driver = createChromeDriver(isHeadless);
            } catch (Exception chromeEx) {
                EdgeOptions edgeOptions = new EdgeOptions();
                edgeOptions.addArguments("--remote-allow-origins=*", "--window-size=1920,1080");
                if (isHeadless) {
                    edgeOptions.addArguments("--headless=new");
                }
                driver = new EdgeDriver(edgeOptions);
            }
        }

        if (!isHeadless) {
            driver.manage().window().maximize();
        }
        wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        portalPage = new WebPortalPage(driver);
    }

    private WebDriver createChromeDriver(boolean isHeadless) {
        ChromeOptions chromeOptions = new ChromeOptions();
        chromeOptions.addArguments("--remote-allow-origins=*");
        chromeOptions.addArguments("--no-sandbox");
        chromeOptions.addArguments("--disable-dev-shm-usage");
        chromeOptions.addArguments("--disable-gpu");
        chromeOptions.addArguments("--window-size=1920,1080");
        if (isHeadless) {
            chromeOptions.addArguments("--headless=new");
        }
        return new ChromeDriver(chromeOptions);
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
        String uniqueEmail = "cuong_" + System.currentTimeMillis() + "@fpt.edu.vn";
        portalPage.enterAuthCredentials(uniqueEmail, "123456");

        // Dự phòng: Nếu trình duyệt chưa gửi form sau khi click, kích hoạt submit trực tiếp
        if (driver.getCurrentUrl().contains("/register")) {
            driver.findElement(By.id("password")).submit();
        }

        try {
            boolean redirected = wait.until(ExpectedConditions.urlContains("/login"));
            Assert.assertTrue(redirected, "TC04 Fail: Đăng ký xong không chuyển hướng về /login.");
        } catch (TimeoutException e) {
            Assert.fail("TC04 Fail: Kẹt tại " + driver.getCurrentUrl() + " với email: " + uniqueEmail);
        }
    }

    @Test(priority = 2, groups = {"smoke", "auth"})
    public void testUserLogin() {
        driver.get(baseUrl + "/login");
        portalPage.enterAuthCredentials("admin@fpt.edu.vn", "123456");

        if (driver.getCurrentUrl().contains("/login")) {
            driver.findElement(By.id("password")).submit();
        }

        boolean redirected = wait.until(ExpectedConditions.urlContains("/dashboard"));
        Assert.assertTrue(redirected,
                "TC05 Fail: Đăng nhập hợp lệ nhưng không vào được /dashboard. URL hiện tại: " + driver.getCurrentUrl());
    }

    @Test(priority = 3, groups = {"smoke", "crud"})
    public void testCrudServiceItem() {
        driver.get(baseUrl + "/admin/services");
        String suffix = String.valueOf(System.currentTimeMillis() % 10000);
        String createdName = "Gói VIP " + suffix;
        String updatedName = "Gói Pro " + suffix;

        // 1. Create (TC07)
        portalPage.saveItem(createdName, "50000");
        Assert.assertTrue(driver.getPageSource().contains(createdName), "TC07 Fail: Thêm mới thất bại.");

        // 2. Update (TC09)
        portalPage.clickEditFirstItem();
        portalPage.saveItem(updatedName, "75000");
        Assert.assertTrue(driver.getPageSource().contains(updatedName), "TC09 Fail: Cập nhật thất bại.");

        // 3. Delete (TC10)
        portalPage.clickDeleteFirstItem();
        Assert.assertFalse(driver.getPageSource().contains(updatedName), "TC10 Fail: Xóa bản ghi thất bại.");
    }

    @AfterClass(alwaysRun = true)
    public void closeBrowser() {
        if (driver != null) {
            driver.quit();
        }
    }
}