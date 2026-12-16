/*
 *  Copyright 2021 Collate
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *  http://www.apache.org/licenses/LICENSE-2.0
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 */

package org.openmetadata.service.mdm;

import static org.openmetadata.common.utils.CommonUtil.listOrEmpty;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.openmetadata.schema.entity.data.Table;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.openmetadata.schema.type.Column;
import org.openmetadata.schema.type.ColumnConstraint;
import org.openmetadata.schema.type.Include;
import org.openmetadata.schema.type.TableConstraint;
import org.openmetadata.schema.utils.ResultList;
import org.openmetadata.service.Entity;
import org.openmetadata.service.jdbi3.ListFilter;
import org.openmetadata.service.jdbi3.TableRepository;
import org.openmetadata.service.mdm.model.ColumnSnapshot;
import org.openmetadata.service.mdm.model.TableSnapshot;
import org.openmetadata.service.util.EntityUtil.Fields;
import org.openmetadata.service.util.FullyQualifiedName;

/**
 * Reads tables from the catalog and maps them to the engine's snapshots. The table snapshot name
 * is the table FQN, so a result can be traced back to the catalog entity without a lookup. The
 * snapshot database is the schema name, which is the product boundary the engine compares.
 */
public class MdmCatalogLoader {
  private static final Logger LOG = LoggerFactory.getLogger(MdmCatalogLoader.class);
  private static final int PAGE_SIZE = 50;
  private static final int SCHEMA_INDEX = 2;

  private final TableRepository tableRepository;

  public MdmCatalogLoader() {
    this((TableRepository) Entity.getEntityRepository(Entity.TABLE));
  }

  public MdmCatalogLoader(TableRepository tableRepository) {
    this.tableRepository = tableRepository;
  }

  public List<TableSnapshot> load(List<String> services) {
    Fields fields = tableRepository.getFields("columns,tableConstraints");
    List<TableSnapshot> snapshots = new ArrayList<>();
    for (String service : services) {
      ListFilter filter = new ListFilter(Include.NON_DELETED).addQueryParam("service", service);
      String after = null;
      do {
        ResultList<Table> page = tableRepository.listAfter(null, fields, filter, PAGE_SIZE, after);
        for (Table table : page.getData()) {
          snapshots.add(toSnapshot(table));
        }
        after = page.getPaging() == null ? null : page.getPaging().getAfter();
      } while (after != null);
      LOG.info("MDM catalog load: service {} done, {} tables so far", service, snapshots.size());
    }
    return snapshots;
  }

  static TableSnapshot toSnapshot(Table table) {
    String tableFqn = table.getFullyQualifiedName();
    String[] parts = FullyQualifiedName.split(tableFqn);
    String schema = parts.length > SCHEMA_INDEX ? parts[SCHEMA_INDEX] : "";
    Set<String> primaryKeys = new HashSet<>();
    Set<String> uniques = new HashSet<>();
    for (TableConstraint constraint : listOrEmpty(table.getTableConstraints())) {
      List<String> columns = listOrEmpty(constraint.getColumns());
      if (columns.size() != 1) {
        continue;
      }
      if (constraint.getConstraintType() == TableConstraint.ConstraintType.PRIMARY_KEY) {
        primaryKeys.add(columns.get(0));
      } else if (constraint.getConstraintType() == TableConstraint.ConstraintType.UNIQUE) {
        uniques.add(columns.get(0));
      }
    }
    List<ColumnSnapshot> columns = new ArrayList<>();
    for (Column column : listOrEmpty(table.getColumns())) {
      columns.add(
          ColumnSnapshot.builder()
              .table(tableFqn)
              .database(schema)
              .name(column.getName())
              .dataType(dataTypeOf(column))
              .comment(column.getDescription() == null ? "" : column.getDescription())
              .primaryKey(
                  column.getConstraint() == ColumnConstraint.PRIMARY_KEY
                      || primaryKeys.contains(column.getName()))
              .unique(
                  column.getConstraint() == ColumnConstraint.UNIQUE
                      || uniques.contains(column.getName()))
              .build());
    }
    return TableSnapshot.builder()
        .name(tableFqn)
        .database(schema)
        .comment(table.getDescription() == null ? "" : table.getDescription())
        .tableType(isView(table) ? TableSnapshot.TYPE_VIEW : TableSnapshot.TYPE_TABLE)
        .columns(columns)
        .build();
  }

  private static boolean isView(Table table) {
    return table.getTableType() != null && table.getTableType().value().endsWith("View");
  }

  private static String dataTypeOf(Column column) {
    if (column.getDataTypeDisplay() != null && !column.getDataTypeDisplay().isBlank()) {
      return column.getDataTypeDisplay().toLowerCase(Locale.ROOT);
    }
    return column.getDataType() == null
        ? null
        : column.getDataType().value().toLowerCase(Locale.ROOT);
  }
}
