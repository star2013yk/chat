ALTER TABLE ai_model
  ADD COLUMN is_default TINYINT NOT NULL DEFAULT 0 COMMENT '1默认模型 0否' AFTER enabled;

ALTER TABLE ai_model_config
  ADD COLUMN is_default TINYINT NOT NULL DEFAULT 0 COMMENT '1默认配置 0否' AFTER enabled;
