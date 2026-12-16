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

package org.openmetadata.service.mdm.engine;

import java.util.Locale;
import java.util.Set;

/** Maps a SQL data type to a coarse family used by element type constraints. */
public final class TypeFamilies {
  public static final String CHARACTER = "character";
  public static final String NUMERIC = "numeric";
  public static final String TEMPORAL = "temporal";
  public static final String OTHER = "other";

  private static final Set<String> CHAR_TYPES =
      Set.of(
          "varchar",
          "char",
          "text",
          "longtext",
          "mediumtext",
          "tinytext",
          "string",
          "nvarchar",
          "character varying");
  private static final Set<String> NUMERIC_TYPES =
      Set.of(
          "int",
          "integer",
          "bigint",
          "smallint",
          "tinyint",
          "decimal",
          "numeric",
          "double",
          "float",
          "real");
  private static final Set<String> TEMPORAL_TYPES = Set.of("datetime", "timestamp", "date", "time");

  private TypeFamilies() {}

  public static String typeFamily(String dataType) {
    if (dataType == null) {
      return OTHER;
    }
    String lowered = dataType.toLowerCase(Locale.ROOT);
    int paren = lowered.indexOf('(');
    String base = (paren >= 0 ? lowered.substring(0, paren) : lowered).strip();
    if (CHAR_TYPES.contains(base)) {
      return CHARACTER;
    }
    if (NUMERIC_TYPES.contains(base)) {
      return NUMERIC;
    }
    if (TEMPORAL_TYPES.contains(base)) {
      return TEMPORAL;
    }
    return OTHER;
  }
}
