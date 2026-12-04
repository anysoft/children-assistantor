# 学校档案与适应

SchoolProfile 保存学校、年级、班级、学年、班主任、起止日期、可选 Course 引用和 Timeline 开关。LearningProfile、SchoolAdaptation 引用同儿童学校档案，数据库组合外键与服务端同时阻止跨儿童关联。

SchoolAdaptation 保存日期、出勤、上学意愿、同伴/师生关系、课堂参与、作业适应、具体说明、来源。未知等级可空或 NOT_RECORDED，不补零，不由缺勤推断拒学、焦虑或家庭问题。

家庭源与教师源分开保留。只有显式开启提醒并满足家庭记录日期/条数配置后，反复记录较低上学意愿才提示照护者交流具体情境；不是学校适应诊断。只有用户勾选的学校档案进入照护者 Timeline；日常适应观察不刷屏。

学校档案附件使用 DEVELOPMENT_SCHOOL 私有 OwnerType；授权校验与原始文件下载均复用共享附件服务。
