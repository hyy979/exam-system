package com.henu.exam.smoke;

import com.gargoylesoftware.htmlunit.WebClient;
import com.gargoylesoftware.htmlunit.util.WebConnectionWrapper;
import com.gargoylesoftware.htmlunit.WebRequest;
import com.gargoylesoftware.htmlunit.WebResponse;
import com.gargoylesoftware.htmlunit.WebResponseData;
import com.gargoylesoftware.htmlunit.html.HtmlPage;
import com.gargoylesoftware.htmlunit.html.HtmlTextInput;
import com.gargoylesoftware.htmlunit.util.NameValuePair;
import com.henu.exam.util.DBUtil;
import org.apache.catalina.WebResourceRoot;
import org.apache.catalina.core.StandardContext;
import org.apache.catalina.startup.Tomcat;
import org.apache.catalina.webresources.DirResourceSet;
import org.apache.catalina.webresources.StandardRoot;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.net.ServerSocket;
import java.nio.file.Files;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertTrue;

public class StudentLoginPageSmokeTest {

    private static final String TEST_NO = "SMOKE2026001";
    private static final String TEST_NAME = "冒烟测试生";

    private static Tomcat tomcat;
    private static String baseUrl;

    @BeforeAll
    static void startTomcat() throws Exception {
        // 造一条学生数据，学生登录只校验学号+姓名，不要求考试存在
        DBUtil.executeUpdate("delete from student where student_no = ?", TEST_NO);
        DBUtil.executeUpdate(
                "insert into student(exam_id, student_no, name, class_name) values (?, ?, ?, ?)",
                999999, TEST_NO, TEST_NAME, "冒烟班");

        int port;
        try (ServerSocket socket = new ServerSocket(0)) {
            port = socket.getLocalPort();
        }

        File baseDir = Files.createTempDirectory("exam-smoke-tomcat").toFile();
        File webappDir = new File("src/main/webapp");
        File classesDir = new File("target/classes");

        tomcat = new Tomcat();
        tomcat.setBaseDir(baseDir.getAbsolutePath());
        tomcat.setPort(port);
        tomcat.getConnector();
        StandardContext ctx = (StandardContext) tomcat.addWebapp("/exam-system", webappDir.getAbsolutePath());
        WebResourceRoot resources = new StandardRoot(ctx);
        resources.addPreResources(new DirResourceSet(resources, "/WEB-INF/classes", classesDir.getAbsolutePath(), "/"));
        ctx.setResources(resources);
        tomcat.start();
        baseUrl = "http://localhost:" + port + "/exam-system";
    }

    @AfterAll
    static void stopTomcat() throws Exception {
        try {
            DBUtil.executeUpdate("delete from student where student_no = ?", TEST_NO);
        } catch (Exception ignored) {
        }
        if (tomcat != null) {
            tomcat.stop();
            tomcat.destroy();
        }
    }

    private WebClient newClient() {
        WebClient client = new WebClient();
        client.getOptions().setCssEnabled(false);
        client.getOptions().setJavaScriptEnabled(true);
        client.getOptions().setThrowExceptionOnScriptError(false);
        // student_login.jsp 用的是 fetch()，HtmlUnit 2.70 必须手动开启 fetch polyfill
        client.getOptions().setFetchPolyfillEnabled(true);
        // 屏蔽 bootstrap 等外网静态资源，避免测试依赖外网
        client.setWebConnection(new WebConnectionWrapper(client.getWebConnection()) {
            @Override
            public WebResponse getResponse(WebRequest request) throws java.io.IOException {
                if (!request.getUrl().toString().startsWith(baseUrl)) {
                    return new WebResponse(new WebResponseData(new byte[0], 200, "OK",
                            Collections.<NameValuePair>emptyList()), request, 0);
                }
                return super.getResponse(request);
            }
        });
        return client;
    }

    @Test
    public void testStudentLoginFailShowsMessage() throws Exception {
        try (WebClient client = newClient()) {
            HtmlPage page = client.getPage(baseUrl + "/student_login.jsp");
            ((HtmlTextInput) page.getElementById("stuId")).type("NO_SUCH_NO");
            ((HtmlTextInput) page.getElementById("stuName")).type("不存在");
            page.getElementById("loginBtn").click();
            client.waitForBackgroundJavaScript(3000);
            String msg = page.getElementById("loginMsg").getTextContent();
            assertTrue(msg.contains("学号不存在或姓名不匹配"), "实际提示: " + msg);
        }
    }

    @Test
    public void testStudentLoginSuccessRedirects() throws Exception {
        try (WebClient client = newClient()) {
            HtmlPage page = client.getPage(baseUrl + "/student_login.jsp");
            ((HtmlTextInput) page.getElementById("stuId")).type(TEST_NO);
            ((HtmlTextInput) page.getElementById("stuName")).type(TEST_NAME);
            page.getElementById("loginBtn").click();
            client.waitForBackgroundJavaScript(5000);
            String url = client.getCurrentWindow().getEnclosedPage().getUrl().toString();
            assertTrue(url.endsWith("/student_main.jsp"), "实际URL: " + url);
        }
    }
}