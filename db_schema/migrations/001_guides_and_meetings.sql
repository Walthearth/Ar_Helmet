-- Upgrade the original seven-table development schema in the selected database.
-- Existing tables and data are not changed. Compare existing columns separately.
CREATE TABLE IF NOT EXISTS `tb_centralized_maintenance_guidelines` (
  id INT NOT NULL AUTO_INCREMENT,
  step INT NULL,
  step_name VARCHAR(255) NULL,
  content TEXT NULL,
  ar_guidance TEXT NULL,
  judgement TEXT NULL,
  evidence TEXT NULL,
  photo_url TEXT NULL,
  PRIMARY KEY (id),
  KEY idx_guide_step (step)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `tb_instruction` (
  fault_id INT NOT NULL AUTO_INCREMENT,
  fault_description TEXT NULL,
  cause_analysis TEXT NULL,
  step TEXT NULL,
  PRIMARY KEY (fault_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `tb_meeting_info` (
  meeting_id INT NOT NULL AUTO_INCREMENT,
  meeting_no BIGINT NOT NULL,
  meeting_name VARCHAR(255) NULL,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  end_time DATETIME NULL,
  create_user_id INT NULL,
  meeting_status TINYINT NOT NULL DEFAULT 0,
  is_delete INT NOT NULL DEFAULT 0,
  PRIMARY KEY (meeting_id),
  UNIQUE KEY uk_meeting_no (meeting_no),
  KEY idx_meeting_creator (create_user_id, is_delete)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- The XML mapper uses meeting_id, while the Java entity uses meeting_no.
CREATE TABLE IF NOT EXISTS `tb_meeting_member` (
  meeting_member_id INT NOT NULL AUTO_INCREMENT,
  meeting_id INT NULL,
  meeting_no VARCHAR(64) NULL,
  user_id INT NULL,
  nick_name VARCHAR(191) NULL,
  join_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  is_delete INT NOT NULL DEFAULT 0,
  PRIMARY KEY (meeting_member_id),
  KEY idx_member_meeting (meeting_id, is_delete),
  KEY idx_member_number (meeting_no, is_delete)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
