CREATE DATABASE IF NOT EXISTS inkflow DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE inkflow;

CREATE TABLE IF NOT EXISTS sys_user (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  username VARCHAR(50) NOT NULL UNIQUE,
  password VARCHAR(100) NOT NULL,
  real_name VARCHAR(50) NOT NULL,
  status TINYINT NOT NULL DEFAULT 1,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS sys_role (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  role_code VARCHAR(50) NOT NULL UNIQUE,
  role_name VARCHAR(50) NOT NULL,
  status TINYINT NOT NULL DEFAULT 1,
  remark VARCHAR(500),
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS sys_menu (
  id BIGINT PRIMARY KEY,
  parent_id BIGINT NOT NULL DEFAULT 0,
  name VARCHAR(50) NOT NULL,
  type VARCHAR(10) NOT NULL,
  path VARCHAR(100),
  icon VARCHAR(50),
  permission VARCHAR(100),
  sort_order INT NOT NULL DEFAULT 0,
  status TINYINT NOT NULL DEFAULT 1
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS sys_user_role (
  user_id BIGINT NOT NULL,
  role_id BIGINT NOT NULL,
  PRIMARY KEY(user_id, role_id),
  CONSTRAINT fk_ur_user FOREIGN KEY(user_id) REFERENCES sys_user(id),
  CONSTRAINT fk_ur_role FOREIGN KEY(role_id) REFERENCES sys_role(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS sys_role_menu (
  role_id BIGINT NOT NULL,
  menu_id BIGINT NOT NULL,
  PRIMARY KEY(role_id, menu_id),
  CONSTRAINT fk_rm_role FOREIGN KEY(role_id) REFERENCES sys_role(id),
  CONSTRAINT fk_rm_menu FOREIGN KEY(menu_id) REFERENCES sys_menu(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS research_project (
  project_id VARCHAR(20) PRIMARY KEY,
  project_name VARCHAR(100) NOT NULL,
  category VARCHAR(20) NOT NULL,
  leader_id BIGINT NOT NULL,
  start_date DATE NOT NULL,
  end_date DATE NOT NULL,
  budget DECIMAL(12,2) NOT NULL DEFAULT 0,
  status VARCHAR(10) NOT NULL,
  attachment VARCHAR(200),
  attachment_name VARCHAR(255),
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_project_leader FOREIGN KEY(leader_id) REFERENCES sys_user(id),
  INDEX idx_project_name(project_name), INDEX idx_project_category(category),
  INDEX idx_project_status(status), INDEX idx_project_start(start_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS paper (
  paper_id BIGINT PRIMARY KEY AUTO_INCREMENT,
  title VARCHAR(200) NOT NULL,
  authors VARCHAR(200),
  journal VARCHAR(100),
  publication_year INT,
  doi VARCHAR(50),
  project_id VARCHAR(20),
  file_url VARCHAR(200),
  file_original_name VARCHAR(255),
  file_size BIGINT,
  is_representative BOOLEAN NOT NULL DEFAULT FALSE,
  abstract TEXT,
  keywords VARCHAR(500),
  remark VARCHAR(500),
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_paper_project FOREIGN KEY(project_id) REFERENCES research_project(project_id),
  INDEX idx_paper_title(title), INDEX idx_paper_year(publication_year), INDEX idx_paper_project(project_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS operation_log (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT,
  username VARCHAR(50),
  module VARCHAR(50) NOT NULL,
  operation VARCHAR(20) NOT NULL,
  target_id VARCHAR(50),
  request_method VARCHAR(10),
  request_uri VARCHAR(200),
  success TINYINT NOT NULL DEFAULT 1,
  ip VARCHAR(50),
  error_message VARCHAR(500),
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_log_time(create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO sys_user(id,username,password,real_name) VALUES
(1,'admin','{noop}123456','系统管理员'),
(2,'researcher','{noop}123456','陈清和') ON DUPLICATE KEY UPDATE username=VALUES(username);
INSERT INTO sys_role(id,role_code,role_name,remark) VALUES
(1,'ADMIN','系统管理员','拥有全部菜单与操作权限'),
(2,'RESEARCHER','科研用户','科研项目与论文成果管理') ON DUPLICATE KEY UPDATE role_name=VALUES(role_name);
INSERT IGNORE INTO sys_user_role VALUES (1,1),(2,2);

INSERT INTO sys_menu(id,parent_id,name,type,path,icon,permission,sort_order) VALUES
(1,0,'山河总览','MENU','/dashboard','LayoutDashboard','dashboard:view',1),
(2,0,'科研项目','MENU','/projects','FolderKanban','project:list',2),
(201,2,'项目查询','BUTTON',NULL,NULL,'project:list',1),
(202,2,'项目详情','BUTTON',NULL,NULL,'project:detail',2),
(203,2,'新增项目','BUTTON',NULL,NULL,'project:add',3),
(204,2,'编辑项目','BUTTON',NULL,NULL,'project:update',4),
(205,2,'删除项目','BUTTON',NULL,NULL,'project:delete',5),
(206,2,'项目附件','BUTTON',NULL,NULL,'project:upload',6),
(207,2,'项目导出','BUTTON',NULL,NULL,'project:export',7),
(3,0,'论文成果','MENU','/papers','ScrollText','paper:list',3),
(301,3,'论文查询','BUTTON',NULL,NULL,'paper:list',1),
(302,3,'论文详情','BUTTON',NULL,NULL,'paper:detail',2),
(303,3,'新增论文','BUTTON',NULL,NULL,'paper:add',3),
(304,3,'编辑论文','BUTTON',NULL,NULL,'paper:update',4),
(305,3,'删除论文','BUTTON',NULL,NULL,'paper:delete',5),
(306,3,'论文附件','BUTTON',NULL,NULL,'paper:upload',6),
(307,3,'论文导出','BUTTON',NULL,NULL,'paper:export',7),
(4,0,'山门治理','DIRECTORY','/system','Settings',NULL,4),
(41,4,'用户管理','MENU','/system/users','Users','system:user',1),
(42,4,'角色管理','MENU','/system/roles','ShieldCheck','system:role',2),
(43,4,'菜单管理','MENU','/system/menus','ListTree','system:menu',3),
(44,4,'操作日志','MENU','/system/logs','History','system:log',4)
ON DUPLICATE KEY UPDATE name=VALUES(name),path=VALUES(path),permission=VALUES(permission);
INSERT INTO sys_role_menu(role_id,menu_id) SELECT 1,id FROM sys_menu ON DUPLICATE KEY UPDATE role_id=VALUES(role_id);
INSERT IGNORE INTO sys_role_menu(role_id,menu_id) VALUES
(2,1),(2,2),(2,201),(2,202),(2,203),(2,204),(2,205),(2,206),(2,207),
(2,3),(2,301),(2,302),(2,303),(2,304),(2,305),(2,306),(2,307);

INSERT INTO research_project(project_id,project_name,category,leader_id,start_date,end_date,budget,status) VALUES
('KY-2026-001','医学影像智能分割关键技术研究','国家级',2,'2026-01-01','2028-12-31',68.00,'进行中'),
('KY-2026-002','多模态医学数据融合与辅助诊断','省部级',1,'2026-02-15','2028-02-14',32.50,'进行中'),
('KY-2026-003','工业视觉缺陷检测平台研发','横向',2,'2026-03-01','2027-02-28',45.80,'进行中'),
('KY-2025-001','肝脏肿瘤精准分割与临床评估','国家级',2,'2025-01-01','2027-12-31',72.00,'进行中'),
('KY-2025-002','轻量级神经网络边缘部署研究','省部级',1,'2025-04-01','2027-03-31',28.00,'延期'),
('KY-2024-001','面向复杂场景的目标识别方法','校级',2,'2024-03-01','2026-02-28',12.00,'已结题'),
('KY-2024-002','医学图像隐私保护与可信计算','省部级',1,'2024-01-01','2026-12-31',30.00,'进行中'),
('KY-2023-001','多尺度特征融合网络研究','国家级',2,'2023-01-01','2025-12-31',65.00,'已结题'),
('KY-2023-002','智慧医疗数据治理系统','横向',1,'2023-06-01','2025-05-31',38.60,'终止'),
('KY-2022-001','深度学习模型可解释性研究','校级',2,'2022-01-01','2023-12-31',10.00,'已结题'),
('KY-2026-004','高校科研成果数字化管理平台','校级',1,'2026-09-01','2027-08-31',8.00,'进行中'),
('KY-2025-003','小样本医学图像识别方法研究','省部级',2,'2025-01-01','2026-12-31',26.00,'延期')
ON DUPLICATE KEY UPDATE project_name=VALUES(project_name);

INSERT INTO paper(title,authors,journal,publication_year,doi,project_id,is_representative,abstract,keywords) VALUES
('基于动态大核注意力的肝脏肿瘤分割方法','陈清和,赵冉','计算机工程与应用',2026,'10.3778/j.issn.1002-8331.2601-001','KY-2026-001',TRUE,'针对肝脏肿瘤边界模糊问题，研究动态大核特征提取与精细分割方法。','医学图像,肿瘤分割,大核注意力'),
('多模态医学影像跨域特征对齐网络','陈清和,林墨','自动化学报',2026,'10.16383/j.aas.c260101','KY-2026-002',TRUE,'研究跨模态医学影像的特征对齐与联合表示学习。','多模态,特征对齐,医学影像'),
('面向工业质检的轻量级缺陷检测算法','陈清和,周远','仪器仪表学报',2026,'10.19650/j.cnki.cjsi.J260101','KY-2026-003',FALSE,'面向工业场景构建轻量级视觉缺陷检测网络。','工业视觉,缺陷检测,轻量化'),
('边界感知的三维肝脏肿瘤分割网络','陈清和,赵冉','中国生物医学工程学报',2025,'10.3969/j.issn.0258-8021.2025.01.001','KY-2025-001',TRUE,'利用边界监督提升小目标与复杂边缘的分割精度。','三维分割,边界感知,肝脏肿瘤'),
('边缘设备上的神经网络量化部署方法','林墨,陈清和','小型微型计算机系统',2025,'10.20009/j.cnki.21-1106/TP.2025-001','KY-2025-002',FALSE,'研究低比特量化与边缘设备推理优化。','模型量化,边缘计算,神经网络'),
('复杂背景下的小目标特征增强方法','陈清和,周远','计算机科学',2024,'10.11896/jsjkx.24010001','KY-2024-001',FALSE,'通过多尺度特征增强改善复杂背景下的小目标识别。','小目标,特征增强,多尺度'),
('联邦医学图像学习中的隐私保护机制','林墨,陈清和','信息安全学报',2024,'10.19363/J.cnki.cn10-1380/tn.2024.01.01','KY-2024-002',TRUE,'探索联邦学习场景中的医学数据隐私保护。','联邦学习,隐私保护,可信计算'),
('多尺度卷积与 Transformer 融合分割模型','陈清和,赵冉','电子学报',2023,'10.12263/DZXB.20230001','KY-2023-001',TRUE,'融合局部卷积与全局注意力进行医学图像分割。','多尺度,Transformer,图像分割'),
('智慧医疗数据质量评估体系研究','林墨,周远','数据分析与知识发现',2023,'10.11925/infotech.20230001','KY-2023-002',FALSE,'建立医疗数据质量评估指标和治理流程。','数据治理,智慧医疗,质量评估'),
('深度神经网络决策过程可视化解释','陈清和,林墨','计算机研究与发展',2022,'10.7544/issn1000-1239.2022.00001','KY-2022-001',FALSE,'通过可视化方法分析深度神经网络的决策依据。','可解释性,可视化,深度学习'),
('基于注意力机制的小样本图像分类','陈清和,赵冉','模式识别与人工智能',2022,'10.16451/j.cnki.issn1003-6059.20220001','KY-2022-001',FALSE,'研究注意力机制在小样本图像分类中的应用。','小样本学习,注意力,图像分类'),
('科研项目成果知识图谱构建方法','林墨,陈清和','现代情报',2026,'10.3969/j.issn.1008-0821.2026.01.001','KY-2026-004',FALSE,'利用知识图谱组织科研项目与论文成果之间的关联。','知识图谱,科研成果,数据管理'),
('不确定性感知的小样本医学图像分割','陈清和,赵冉','生物医学工程学杂志',2025,'10.7507/1001-5515.20250001','KY-2025-003',TRUE,'利用不确定性估计改善小样本条件下的医学图像分割。','小样本,不确定性,医学图像'),
('高校科研数据标准化管理实践','林墨,周远','实验技术与管理',2024,'10.16791/j.cnki.sjg.2024.01.001',NULL,FALSE,'讨论高校科研数据的标准化管理流程。','科研管理,数据标准,高校'),
('基于频域解耦的医学图像泛化分割','陈清和,林墨','软件学报',2024,'10.13328/j.cnki.jos.007001','KY-2025-003',FALSE,'通过频域解耦提升模型跨中心泛化能力。','频域解耦,泛化分割,医学图像'),
('多任务学习驱动的医学影像分析','陈清和,赵冉','计算机辅助设计与图形学学报',2023,'10.3724/SP.J.1089.2023.00001','KY-2023-001',FALSE,'利用多任务学习联合优化分类与分割性能。','多任务学习,医学影像,联合优化'),
('面向临床应用的模型评估方法研究','林墨,陈清和','中国卫生信息管理杂志',2022,'10.3969/j.issn.1672-5166.2022.01.001',NULL,FALSE,'研究医学人工智能模型的临床评估方法。','临床评估,模型评价,医学人工智能')
ON DUPLICATE KEY UPDATE title=VALUES(title);
