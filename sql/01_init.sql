-- ============================================================
-- research-grant-platform 初始化脚本（15 张表 + 种子数据）
-- 执行方式：IDEA 内置 Database 窗口 -> 打开本文件 -> 全选执行（或点 ▶ 执行整个脚本）
-- 注意：sys_user 的密码为占位符，执行完本文件后再执行 99_local_password.sql 设置本地测试密码
-- ============================================================

CREATE DATABASE IF NOT EXISTS grant_platform
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
USE grant_platform;

CREATE TABLE sys_user (
  id BIGINT NOT NULL PRIMARY KEY COMMENT '雪花ID',
  job_no VARCHAR(32) NOT NULL COMMENT '工号',
  name VARCHAR(64) NOT NULL COMMENT '姓名',
  phone VARCHAR(32) DEFAULT NULL,
  id_card_no VARCHAR(32) DEFAULT NULL,
  password_hash VARCHAR(128) DEFAULT NULL COMMENT 'MD5(password+salt)，可为NULL表示统一认证账号',
  salt VARCHAR(32) DEFAULT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'normal' COMMENT 'normal/disable',
  dept_id BIGINT DEFAULT NULL COMMENT '所属单位',
  cur_role_id BIGINT DEFAULT NULL COMMENT '当前角色（Redis 为准，此处持久化主角色）',
  basic_info TEXT DEFAULT NULL COMMENT '基本信息JSON（不可自行编辑）',
  detail_info TEXT DEFAULT NULL COMMENT '详细信息JSON（可自行编辑）',
  deleted TINYINT NOT NULL DEFAULT 0,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_job_no (job_no, deleted),
  UNIQUE KEY uk_phone (phone, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

CREATE TABLE sys_role (
  id BIGINT NOT NULL PRIMARY KEY,
  code VARCHAR(32) NOT NULL COMMENT 'researcher/dept_secretary/research_office/admin',
  name VARCHAR(64) NOT NULL,
  deleted TINYINT NOT NULL DEFAULT 0,
  UNIQUE KEY uk_code (code, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色表';

CREATE TABLE sys_user_role (
  user_id BIGINT NOT NULL,
  role_id BIGINT NOT NULL,
  is_main TINYINT NOT NULL DEFAULT 0 COMMENT '1=主角色',
  PRIMARY KEY (user_id, role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户角色关联';

CREATE TABLE sys_menu (
  id BIGINT NOT NULL PRIMARY KEY,
  parent_id BIGINT DEFAULT 0,
  title VARCHAR(64) NOT NULL,
  perm VARCHAR(128) DEFAULT NULL COMMENT '权限串，如 project:submit',
  path VARCHAR(128) DEFAULT NULL,
  sort INT DEFAULT 0,
  deleted TINYINT NOT NULL DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='菜单与权限';

CREATE TABLE sys_role_menu (
  role_id BIGINT NOT NULL,
  menu_id BIGINT NOT NULL,
  PRIMARY KEY (role_id, menu_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色菜单关联';

CREATE TABLE sys_dept (
  id BIGINT NOT NULL PRIMARY KEY,
  parent_id BIGINT DEFAULT 0,
  title VARCHAR(128) NOT NULL COMMENT '单位名称（注意用 title 而非 name）',
  principal VARCHAR(64) DEFAULT NULL,
  phone VARCHAR(32) DEFAULT NULL,
  sort INT DEFAULT 0,
  status TINYINT NOT NULL DEFAULT 1,
  deleted TINYINT NOT NULL DEFAULT 0,
  KEY idx_parent (parent_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='组织机构';

CREATE TABLE sys_dict (
  id BIGINT NOT NULL PRIMARY KEY,
  code VARCHAR(64) NOT NULL COMMENT '字典分组，如 project_category',
  parent_id BIGINT DEFAULT 0,
  ancestors VARCHAR(500) NOT NULL DEFAULT '' COMMENT '祖级路径，逗号分隔，必须字符串',
  title VARCHAR(128) NOT NULL,
  sequence INT DEFAULT 0,
  deleted TINYINT NOT NULL DEFAULT 0,
  KEY idx_code_parent (code, parent_id),
  KEY idx_code_title (code, title, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='字典与树形预置数据';

CREATE TABLE sys_oper_log (
  id BIGINT NOT NULL PRIMARY KEY,
  operator_id BIGINT DEFAULT NULL,
  operator_name VARCHAR(64) DEFAULT NULL,
  uri VARCHAR(255) DEFAULT NULL,
  http_method VARCHAR(16) DEFAULT NULL,
  params TEXT DEFAULT NULL COMMENT '脱敏后参数',
  result_code INT DEFAULT NULL,
  cost_ms BIGINT DEFAULT NULL,
  ip VARCHAR(64) DEFAULT NULL,
  error_msg VARCHAR(500) DEFAULT NULL,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_operator_time (operator_id, create_time),
  KEY idx_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作日志';

CREATE TABLE rms_project (
  id BIGINT NOT NULL PRIMARY KEY,
  project_no VARCHAR(64) DEFAULT NULL COMMENT '立项编号',
  title VARCHAR(255) NOT NULL COMMENT '项目名称',
  approve_org VARCHAR(128) DEFAULT NULL,
  category_id BIGINT DEFAULT NULL COMMENT '项目类别（字典树）',
  level VARCHAR(32) DEFAULT NULL,
  project_period VARCHAR(32) DEFAULT NULL COMMENT '项目周期，避开 MySQL 8 关键字 period',
  approve_date DATE DEFAULT NULL,
  start_date DATE DEFAULT NULL,
  mid_check_date DATE DEFAULT NULL,
  end_date DATE DEFAULT NULL,
  project_status TINYINT NOT NULL DEFAULT 1 COMMENT '1进行中 2已结项 3已终止',
  approve_fund DECIMAL(12,2) DEFAULT NULL,
  self_fund DECIMAL(12,2) DEFAULT NULL,
  school_fund DECIMAL(12,2) DEFAULT NULL,
  school_self_fund DECIMAL(12,2) DEFAULT NULL,
  school_role TINYINT DEFAULT NULL COMMENT '1牵头 2参与',
  budget_file_id BIGINT DEFAULT NULL COMMENT '预算文件附件ID',
  has_change TINYINT NOT NULL DEFAULT 1 COMMENT '1未变更 2已变更',
  audit_status INT NOT NULL DEFAULT -1 COMMENT '-1草稿 1待审核 11院部通过 12院部驳回 21科研处通过 22科研处驳回 41已退回',
  audit_time DATETIME DEFAULT NULL,
  version INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  owner_id BIGINT NOT NULL COMMENT '绩效归属者/填报人',
  dept_id BIGINT NOT NULL COMMENT '归属单位，决定院部可见性',
  deleted TINYINT NOT NULL DEFAULT 0,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_dept_status_time (dept_id, audit_status, create_time),
  KEY idx_owner_status (owner_id, audit_status),
  KEY idx_project_no (project_no, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='纵向项目主表';

CREATE TABLE rms_paper (
  id BIGINT NOT NULL PRIMARY KEY,
  title VARCHAR(255) NOT NULL COMMENT '论文名称',
  journal VARCHAR(128) NOT NULL,
  published_date DATE NOT NULL,
  paper_type VARCHAR(32) DEFAULT NULL,
  journal_level VARCHAR(32) DEFAULT NULL,
  cited_level VARCHAR(128) DEFAULT NULL COMMENT '多选，逗号分隔字典值',
  cas_zone VARCHAR(16) DEFAULT NULL,
  jcr_zone VARCHAR(16) DEFAULT NULL,
  impact_factor DECIMAL(8,3) DEFAULT NULL,
  doi VARCHAR(128) DEFAULT NULL,
  issn VARCHAR(32) DEFAULT NULL,
  cn VARCHAR(32) DEFAULT NULL,
  project_no VARCHAR(64) DEFAULT NULL COMMENT '依托项目编号',
  school_role TINYINT DEFAULT NULL COMMENT '1第一单位 2非第一单位',
  audit_status INT NOT NULL DEFAULT -1,
  audit_time DATETIME DEFAULT NULL,
  version INT NOT NULL DEFAULT 0,
  owner_id BIGINT NOT NULL,
  dept_id BIGINT NOT NULL,
  deleted TINYINT NOT NULL DEFAULT 0,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_dept_status_time (dept_id, audit_status, create_time),
  KEY idx_owner_status (owner_id, audit_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='论文主表';

CREATE TABLE rms_patent (
  id BIGINT NOT NULL PRIMARY KEY,
  title VARCHAR(255) NOT NULL COMMENT '专利名称',
  patent_type TINYINT DEFAULT NULL COMMENT '1发明 2实用新型 3外观设计',
  patent_status TINYINT DEFAULT NULL COMMENT '1申请 2公开 3授权 4撤回 5驳回',
  apply_no VARCHAR(64) NOT NULL,
  apply_date DATE NOT NULL,
  pub_no VARCHAR(64) DEFAULT NULL,
  pub_date DATE DEFAULT NULL,
  grant_no VARCHAR(64) DEFAULT NULL,
  grant_date DATE DEFAULT NULL,
  apply_type TINYINT DEFAULT NULL,
  patent_scope TINYINT DEFAULT NULL,
  is_service_invention TINYINT DEFAULT NULL,
  is_apply TINYINT DEFAULT NULL,
  is_industry_joint TINYINT DEFAULT NULL,
  is_pct TINYINT DEFAULT NULL,
  major_type VARCHAR(32) DEFAULT NULL,
  project_no VARCHAR(64) DEFAULT NULL,
  school_role TINYINT DEFAULT NULL,
  audit_status INT NOT NULL DEFAULT -1,
  audit_time DATETIME DEFAULT NULL,
  version INT NOT NULL DEFAULT 0,
  owner_id BIGINT NOT NULL,
  dept_id BIGINT NOT NULL,
  deleted TINYINT NOT NULL DEFAULT 0,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_dept_status_time (dept_id, audit_status, create_time),
  KEY idx_owner_status (owner_id, audit_status),
  UNIQUE KEY uk_apply_no (apply_no, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='专利主表';

CREATE TABLE rms_person (
  id BIGINT NOT NULL PRIMARY KEY,
  biz_type VARCHAR(16) NOT NULL COMMENT 'PROJECT/PAPER/PATENT',
  biz_id BIGINT NOT NULL,
  sequence INT NOT NULL DEFAULT 1 COMMENT '拖拽排序序号',
  affiliation_type TINYINT NOT NULL COMMENT '1校内 2校外',
  identity_type TINYINT NOT NULL COMMENT '1教师 2博士 3硕士 4本科 5其他',
  job_no VARCHAR(32) DEFAULT NULL,
  name VARCHAR(64) NOT NULL,
  org_title VARCHAR(128) DEFAULT NULL,
  academic_title_name VARCHAR(64) DEFAULT NULL,
  degree TINYINT DEFAULT NULL,
  member_role TINYINT DEFAULT NULL COMMENT '项目成员角色 1负责人 2主要参与人 3参与人',
  author_type TINYINT DEFAULT NULL COMMENT '论文作者类型 1第一作者 2通讯作者 ...',
  deleted TINYINT NOT NULL DEFAULT 0,
  KEY idx_biz (biz_type, biz_id, sequence)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='成员/作者/发明人合一子表';

CREATE TABLE rms_project_org (
  id BIGINT NOT NULL PRIMARY KEY,
  project_id BIGINT NOT NULL,
  sequence INT NOT NULL DEFAULT 1,
  org_title VARCHAR(128) NOT NULL,
  principal VARCHAR(64) NOT NULL,
  org_type VARCHAR(32) DEFAULT NULL,
  approve_fund DECIMAL(12,2) DEFAULT NULL,
  self_fund DECIMAL(12,2) DEFAULT NULL,
  org_role TINYINT DEFAULT NULL COMMENT '1牵头 2参与',
  deleted TINYINT NOT NULL DEFAULT 0,
  KEY idx_project (project_id, sequence)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='项目单位子表';

CREATE TABLE rms_attachment (
  id BIGINT NOT NULL PRIMARY KEY,
  biz_type VARCHAR(16) NOT NULL COMMENT 'PROJECT/PAPER/PATENT/EXEC',
  biz_id BIGINT DEFAULT NULL COMMENT '上传时可先为空，绑定业务后回填',
  file_name VARCHAR(255) NOT NULL,
  file_path VARCHAR(500) NOT NULL,
  file_size BIGINT NOT NULL,
  uploader_id BIGINT NOT NULL,
  deleted TINYINT NOT NULL DEFAULT 0,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_biz (biz_type, biz_id),
  KEY idx_uploader (uploader_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='附件表';

CREATE TABLE rms_audit_record (
  id BIGINT NOT NULL PRIMARY KEY,
  biz_type VARCHAR(16) NOT NULL COMMENT 'PROJECT/PAPER/PATENT/EXEC',
  biz_id BIGINT NOT NULL,
  from_status INT NOT NULL,
  to_status INT NOT NULL,
  action VARCHAR(32) NOT NULL COMMENT 'SUBMIT/DEPT_PASS/DEPT_REJECT/FINAL_PASS/FINAL_REJECT/RETURN',
  operator_id BIGINT NOT NULL,
  operator_name VARCHAR(64) DEFAULT NULL,
  opinion VARCHAR(500) DEFAULT NULL COMMENT '审核意见',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_biz (biz_type, biz_id, create_time),
  KEY idx_operator_time (operator_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='只读审核记录表，禁止 UPDATE/DELETE';

INSERT INTO sys_role (id, code, name) VALUES
 (1001,'researcher','科研人员'),
 (1002,'dept_secretary','院部科研秘书'),
 (1003,'research_office','科研处管理员'),
 (1004,'admin','系统管理员');

-- 密码占位：实际值由你在本地用 MD5(password+salt) 生成，切勿把示例密码提交到 GitHub
INSERT INTO sys_user (id, job_no, name, status, dept_id, cur_role_id, password_hash, salt) VALUES
 (2001,'T0001','张教师','normal',3001,1001,'<本地生成>','<本地生成>'),
 (2002,'A0001','院部秘书','normal',3001,1002,'<本地生成>','<本地生成>'),
 (2003,'A0002','科研处','normal',3000,1003,'<本地生成>','<本地生成>');

INSERT INTO sys_user_role (user_id, role_id, is_main) VALUES
 (2001,1001,1), (2002,1002,1), (2003,1003,1);

INSERT INTO sys_dept (id, parent_id, title, principal) VALUES
 (3000,0,'学校科研处','科研处'),
 (3001,3000,'计算机学院','王院长'),
 (3002,3000,'数学学院','李院长');

INSERT INTO sys_menu (id, parent_id, title, perm, path, sort) VALUES
 (4001,0,'申报管理',NULL,'/declare',1),
 (4002,4001,'项目列表','project:list','/project',1),
 (4003,4001,'提交项目','project:submit','/project/submit',2),
 (4004,4001,'论文列表','paper:list','/paper',3),
 (4005,4001,'专利列表','patent:list','/patent',4),
 (4006,0,'审核工作台',NULL,'/audit',2),
 (4007,4006,'审核决定','audit:decide','/audit/decide',1),
 (4008,4006,'审核记录','audit:list','/audit/records',2),
 (4009,0,'系统管理',NULL,'/system',3),
 (4010,4009,'账号列表','system:account:list','/account',1),
 (4011,4009,'账号编辑','system:account:edit','/account/edit',2),
 (4012,4009,'操作日志','system:log:list','/oper-log',3);

INSERT INTO sys_role_menu (role_id, menu_id) VALUES
 (1001,4002),(1001,4003),(1001,4004),(1001,4005),
 (1002,4002),(1002,4004),(1002,4005),(1002,4006),(1002,4007),(1002,4008),
 (1003,4002),(1003,4004),(1003,4005),(1003,4006),(1003,4007),(1003,4008),
 (1004,4010),(1004,4011),(1004,4012);
