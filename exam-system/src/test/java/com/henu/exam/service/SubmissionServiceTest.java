package com.henu.exam.service;

import com.henu.exam.dao.StudentDao;
import com.henu.exam.dao.SubmissionDao;
import com.henu.exam.entity.Submission;
import org.easymock.EasyMock;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNull;

public class SubmissionServiceTest {

    @Test
    public void testPackAllSubmissions_NoData() throws Exception {
        // 1. 创建 Mock 的 DAO 对象
        SubmissionDao mockSubmissionDao = EasyMock.createMock(SubmissionDao.class);
        StudentDao mockStudentDao = EasyMock.createMock(StudentDao.class);

        // 2. 录制预期行为：假设数据库里查不到任何提交记录（返回空列表）
        EasyMock.expect(mockSubmissionDao.listByExamId(1)).andReturn(new ArrayList<Submission>());
        EasyMock.replay(mockSubmissionDao);

        // 3. 实例化 Service，并注入 Mock 对象
        SubmissionService service = new SubmissionService();
        // 通过反射强行把 mock 对象塞进去，或者修改 Service 提供 setter 方法
        java.lang.reflect.Field field1 = SubmissionService.class.getDeclaredField("submissionDao");
        field1.setAccessible(true);
        field1.set(service, mockSubmissionDao);

        // 4. 调用方法
        File tempDir = new File("D:/test_temp");
        File result = service.packAllSubmissions(1, tempDir, "D:/fake_path");

        // 5. 断言：如果没有提交记录，应该返回 null
        assertNull(result, "无提交记录时应该返回 null");

        // 6. 验证 Mock 行为
        EasyMock.verify(mockSubmissionDao);
        System.out.println("无数据异常场景测试通过：返回 null");
    }
}