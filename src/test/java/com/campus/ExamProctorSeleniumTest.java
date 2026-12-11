package com.campus;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExamProctorSeleniumTest {

    private WebDriver driver;
    private String examUrl;

    @BeforeEach
    void setUp() {
        examUrl = System.getProperty("exam.url", "http://127.0.0.1:30080");
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--headless=new", "--no-sandbox", "--disable-dev-shm-usage");
        driver = new ChromeDriver(options);
        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(10));
    }

    @Test
    void shouldLoadProctorPortalAndSubmitAnswer() {
        driver.get(examUrl);

        String heading = driver.findElement(By.id("portal-title")).getText();
        assertTrue(heading.contains("Lab Exam Proctoring Active"));

        String banner = driver.findElement(By.id("status-banner")).getText();
        assertTrue(banner.contains("Tab switching is monitored"));

        driver.findElement(By.id("submit-btn")).click();
        String result = driver.findElement(By.id("result")).getText();
        assertEquals("ANSWER_SUBMITTED", result);
    }

    @AfterEach
    void tearDown() {
        if (driver != null) {
            driver.quit();
        }
    }
}