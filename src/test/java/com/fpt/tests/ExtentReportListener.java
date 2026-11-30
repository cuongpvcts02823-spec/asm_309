package com.fpt.tests;

import java.io.File;

import org.testng.ITestContext;
import org.testng.ITestListener;
import org.testng.ITestResult;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.Status;
import com.aventstack.extentreports.reporter.ExtentSparkReporter;

public class ExtentReportListener implements ITestListener {
    private ExtentReports extent;
    private ExtentTest test;

    @Override
    public void onStart(ITestContext context) {
        File reportDir = new File("test-output");
        if (!reportDir.exists()) reportDir.mkdirs();

        ExtentSparkReporter spark = new ExtentSparkReporter("test-output/ExtentReport.html");
        extent = new ExtentReports();
        extent.attachReporter(spark);
        extent.setSystemInfo("Sinh viên", "Phùng Vũ Chính Cương");
        extent.setSystemInfo("Lớp", "SD21305");
        extent.setSystemInfo("Môn học", "Kiểm thử nâng cao cùng AI (Java)");
    }

    @Override
    public void onTestStart(ITestResult result) {
        test = extent.createTest(result.getMethod().getMethodName());
        test.assignCategory(result.getMethod().getGroups());
    }

    @Override
    public void onTestSuccess(ITestResult result) {
        test.log(Status.PASS, "Kiểm thử đạt yêu cầu.");
    }

    @Override
    public void onTestFailure(ITestResult result) {
        test.log(Status.FAIL, "Lỗi phát sinh: " + result.getThrowable().getMessage());
    }

    @Override
    public void onFinish(ITestContext context) {
        if (extent != null) extent.flush();
    }
}