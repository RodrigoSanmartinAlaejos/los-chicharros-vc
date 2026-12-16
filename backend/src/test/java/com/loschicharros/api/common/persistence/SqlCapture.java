package com.loschicharros.api.common.persistence;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.hibernate.resource.jdbc.spi.StatementInspector;

/** Guarda el SQL que Hibernate manda a la base, para {@link PessimisticLockSqlIT}. */
public class SqlCapture implements StatementInspector {

  static final List<String> STATEMENTS = new CopyOnWriteArrayList<>();

  @Override
  public String inspect(String sql) {
    STATEMENTS.add(sql);
    return sql;
  }
}
