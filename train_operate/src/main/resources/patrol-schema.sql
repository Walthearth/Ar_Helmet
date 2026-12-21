CREATE TABLE IF NOT EXISTS tb_patrol_template_version (
 flow_id VARCHAR(24) NOT NULL,
 revision INT NOT NULL,
 payload MEDIUMTEXT NOT NULL,
 editor_id INT NOT NULL,
 published_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 PRIMARY KEY (flow_id,revision)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS tb_patrol_default (
 scope_id VARCHAR(32) PRIMARY KEY,
 flow_id VARCHAR(24) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS tb_patrol_submission (
 task_id CHAR(36) NOT NULL PRIMARY KEY,
 owner_id INT NOT NULL,
 flow_id VARCHAR(24) NOT NULL,
 revision INT NOT NULL,
 payload MEDIUMTEXT NOT NULL,
 submitted_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 INDEX by_user(owner_id,submitted_at),
 FOREIGN KEY (flow_id,revision) REFERENCES tb_patrol_template_version(flow_id,revision)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
