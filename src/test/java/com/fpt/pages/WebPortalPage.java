package com.fpt.pages;

import java.time.Duration;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public class WebPortalPage {
    private WebDriver driver;
    private WebDriverWait wait;

    // Tập trung toàn bộ Locators giao diện tại một lớp duy nhất
    private By emailField = By.id("email");
    private By passwordField = By.id("password");
    private By submitButton = By.id("btn-submit");

    private By itemIdField = By.id("item-id");
    private By itemNameField = By.id("item-name");
    private By itemPriceField = By.id("item-price");
    private By saveButton = By.id("btn-save");
    private By editFirstButton = By.cssSelector("a.btn-edit");
    private By deleteFirstButton = By.cssSelector("a.btn-delete");

    public WebPortalPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(10));
    }

    public void enterAuthCredentials(String email, String password) {
        wait.until(ExpectedConditions.visibilityOfElementLocated(emailField)).clear();
        driver.findElement(emailField).sendKeys(email);
        driver.findElement(passwordField).clear();
        driver.findElement(passwordField).sendKeys(password);
        wait.until(ExpectedConditions.elementToBeClickable(submitButton)).click();
    }

    public void saveItem(String name, String price) {
        wait.until(ExpectedConditions.visibilityOfElementLocated(itemNameField)).clear();
        driver.findElement(itemNameField).sendKeys(name);
        driver.findElement(itemPriceField).clear();
        driver.findElement(itemPriceField).sendKeys(price);

        WebElement currentSaveBtn = wait.until(ExpectedConditions.elementToBeClickable(saveButton));
        currentSaveBtn.click();

        // Chờ trình duyệt hoàn tất POST -> Redirect và tải lại bảng mới
        wait.until(ExpectedConditions.stalenessOf(currentSaveBtn));
        wait.until(ExpectedConditions.presenceOfElementLocated(By.tagName("table")));
    }

    public void clickEditFirstItem() {
        wait.until(ExpectedConditions.presenceOfElementLocated(By.tagName("table")));
        WebElement editBtn = wait.until(ExpectedConditions.elementToBeClickable(editFirstButton));
        editBtn.click();

        // Chờ trang chuyển hẳn sang chế độ Sửa và nạp xong ID bản ghi vào form
        wait.until(ExpectedConditions.urlContains("editId="));
        wait.until(ExpectedConditions.attributeToBeNotEmpty(driver.findElement(itemIdField), "value"));
    }

    public void clickDeleteFirstItem() {
        wait.until(ExpectedConditions.presenceOfElementLocated(By.tagName("table")));
        WebElement deleteBtn = wait.until(ExpectedConditions.elementToBeClickable(deleteFirstButton));
        deleteBtn.click();

        // Chờ trang tải lại sau khi xóa xong bản ghi
        wait.until(ExpectedConditions.stalenessOf(deleteBtn));
        wait.until(ExpectedConditions.presenceOfElementLocated(By.tagName("table")));
    }
}