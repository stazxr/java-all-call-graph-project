package demo.lineage.mapper;

import org.apache.ibatis.annotations.*;

@Mapper
public interface SpecialDmlMapper {
    int mysqlUpsertXml();

    @Insert("INSERT INTO demo_user(id,user_name) VALUES(1,'demo') ON DUPLICATE KEY UPDATE user_name=VALUES(user_name)")
    int mysqlUpsertAnnotation();

    int mysqlReplaceXml();

    @Insert("REPLACE INTO demo_user(id,user_name) VALUES(1,'demo')")
    int mysqlReplaceAnnotation();

    int mysqlIgnoreXml();

    @Insert("INSERT IGNORE INTO demo_user(id,user_name) VALUES(1,'demo')")
    int mysqlIgnoreAnnotation();

    int mysqlNegativeXml();

    @Insert("INSERT INTO demo_user(id,user_name) VALUES(1,'ON DUPLICATE KEY UPDATE')")
    int mysqlNegativeAnnotation();

    int gaussMergeBothXml();

    @Update("MERGE INTO demo_user t USING demo_user_stage s ON (t.id=s.id) WHEN MATCHED THEN UPDATE SET t.user_name=s.user_name WHEN NOT MATCHED THEN INSERT (id,user_name) VALUES (s.id,s.user_name)")
    int gaussMergeBothAnnotation();

    int gaussMergeUpdateXml();

    @Update("MERGE INTO demo_user t USING demo_user_stage s ON (t.id=s.id) WHEN MATCHED THEN UPDATE SET t.user_name=s.user_name")
    int gaussMergeUpdateAnnotation();

    int gaussMergeInsertXml();

    @Update("MERGE INTO demo_user t USING demo_user_stage s ON (t.id=s.id) WHEN NOT MATCHED THEN INSERT (id,user_name) VALUES (s.id,s.user_name)")
    int gaussMergeInsertAnnotation();

    int gaussMergeSubqueryXml();

    @Update("MERGE INTO demo_user t USING (SELECT id,user_name FROM demo_user_stage WHERE id IN (SELECT user_id FROM demo_order)) s ON (t.id=s.id) WHEN MATCHED THEN UPDATE SET t.user_name=s.user_name WHEN NOT MATCHED THEN INSERT (id,user_name) VALUES (s.id,s.user_name)")
    int gaussMergeSubqueryAnnotation();

    int gaussMergeDeleteXml();

    @Update("MERGE INTO demo_user t USING demo_user_stage s ON (t.id=s.id) WHEN MATCHED THEN UPDATE SET t.user_name=s.user_name DELETE WHERE (t.id=1)")
    int gaussMergeDeleteAnnotation();

    int gaussConflictUpdateXml();

    @Insert("INSERT INTO demo_user(id,user_name) VALUES(1,'demo') ON CONFLICT (id) DO UPDATE SET user_name=EXCLUDED.user_name")
    int gaussConflictUpdateAnnotation();

    int gaussConflictNothingXml();

    @Insert("INSERT INTO demo_user(id,user_name) VALUES(1,'demo') ON CONFLICT (id) DO NOTHING")
    int gaussConflictNothingAnnotation();
}
