package demo.lineage.service;

import demo.lineage.mapper.SpecialDmlMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class SpecialDmlScenarioService {
    private final SpecialDmlMapper mapper;
    private final JdbcTemplate jdbc;

    public SpecialDmlScenarioService(SpecialDmlMapper mapper, JdbcTemplate jdbc) {
        this.mapper = mapper;
        this.jdbc = jdbc;
    }

    public void mysqlUpsertXml() {
        mapper.mysqlUpsertXml();
    }

    public void mysqlUpsertAnnotation() {
        mapper.mysqlUpsertAnnotation();
    }

    public void mysqlUpsertJdbc() {
        jdbc.update("INSERT INTO demo_user(id,user_name) VALUES(1,'demo') ON DUPLICATE KEY UPDATE user_name=VALUES(user_name)");
    }

    public void mysqlReplaceXml() {
        mapper.mysqlReplaceXml();
    }

    public void mysqlReplaceAnnotation() {
        mapper.mysqlReplaceAnnotation();
    }

    public void mysqlReplaceJdbc() {
        jdbc.update("REPLACE INTO demo_user(id,user_name) VALUES(1,'demo')");
    }

    public void mysqlIgnoreXml() {
        mapper.mysqlIgnoreXml();
    }

    public void mysqlIgnoreAnnotation() {
        mapper.mysqlIgnoreAnnotation();
    }

    public void mysqlIgnoreJdbc() {
        jdbc.update("INSERT IGNORE INTO demo_user(id,user_name) VALUES(1,'demo')");
    }

    public void mysqlNegativeXml() {
        mapper.mysqlNegativeXml();
    }

    public void mysqlNegativeAnnotation() {
        mapper.mysqlNegativeAnnotation();
    }

    public void mysqlNegativeJdbc() {
        jdbc.update("INSERT INTO demo_user(id,user_name) VALUES(1,'ON DUPLICATE KEY UPDATE')");
    }

    public void gaussMergeBothXml() {
        mapper.gaussMergeBothXml();
    }

    public void gaussMergeBothAnnotation() {
        mapper.gaussMergeBothAnnotation();
    }

    public void gaussMergeBothJdbc() {
        jdbc.update("MERGE INTO demo_user t USING demo_user_stage s ON (t.id=s.id) WHEN MATCHED THEN UPDATE SET t.user_name=s.user_name WHEN NOT MATCHED THEN INSERT (id,user_name) VALUES (s.id,s.user_name)");
    }

    public void gaussMergeUpdateXml() {
        mapper.gaussMergeUpdateXml();
    }

    public void gaussMergeUpdateAnnotation() {
        mapper.gaussMergeUpdateAnnotation();
    }

    public void gaussMergeUpdateJdbc() {
        jdbc.update("MERGE INTO demo_user t USING demo_user_stage s ON (t.id=s.id) WHEN MATCHED THEN UPDATE SET t.user_name=s.user_name");
    }

    public void gaussMergeInsertXml() {
        mapper.gaussMergeInsertXml();
    }

    public void gaussMergeInsertAnnotation() {
        mapper.gaussMergeInsertAnnotation();
    }

    public void gaussMergeInsertJdbc() {
        jdbc.update("MERGE INTO demo_user t USING demo_user_stage s ON (t.id=s.id) WHEN NOT MATCHED THEN INSERT (id,user_name) VALUES (s.id,s.user_name)");
    }

    public void gaussMergeSubqueryXml() {
        mapper.gaussMergeSubqueryXml();
    }

    public void gaussMergeSubqueryAnnotation() {
        mapper.gaussMergeSubqueryAnnotation();
    }

    public void gaussMergeSubqueryJdbc() {
        jdbc.update("MERGE INTO demo_user t USING (SELECT id,user_name FROM demo_user_stage WHERE id IN (SELECT user_id FROM demo_order)) s ON (t.id=s.id) WHEN MATCHED THEN UPDATE SET t.user_name=s.user_name WHEN NOT MATCHED THEN INSERT (id,user_name) VALUES (s.id,s.user_name)");
    }

    public void gaussMergeDeleteXml() {
        mapper.gaussMergeDeleteXml();
    }

    public void gaussMergeDeleteAnnotation() {
        mapper.gaussMergeDeleteAnnotation();
    }

    public void gaussMergeDeleteJdbc() {
        jdbc.update("MERGE INTO demo_user t USING demo_user_stage s ON (t.id=s.id) WHEN MATCHED THEN UPDATE SET t.user_name=s.user_name DELETE WHERE (t.id=1)");
    }

    public void gaussConflictUpdateXml() {
        mapper.gaussConflictUpdateXml();
    }

    public void gaussConflictUpdateAnnotation() {
        mapper.gaussConflictUpdateAnnotation();
    }

    public void gaussConflictUpdateJdbc() {
        jdbc.update("INSERT INTO demo_user(id,user_name) VALUES(1,'demo') ON CONFLICT (id) DO UPDATE SET user_name=EXCLUDED.user_name");
    }

    public void gaussConflictNothingXml() {
        mapper.gaussConflictNothingXml();
    }

    public void gaussConflictNothingAnnotation() {
        mapper.gaussConflictNothingAnnotation();
    }

    public void gaussConflictNothingJdbc() {
        jdbc.update("INSERT INTO demo_user(id,user_name) VALUES(1,'demo') ON CONFLICT (id) DO NOTHING");
    }
}
