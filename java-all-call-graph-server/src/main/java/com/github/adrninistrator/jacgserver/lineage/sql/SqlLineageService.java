package com.github.adrninistrator.jacgserver.lineage.sql;
import java.util.*;
public final class SqlLineageService {
 private final MapperScanResult scan;
 public SqlLineageService(MapperScanResult scan){this.scan=Objects.requireNonNull(scan);}
 public List<MapperSqlInfo> query(String namespace,String method){return scan.index.find(namespace,method);}
 public MapperScanResult scanResult(){return scan;}
}