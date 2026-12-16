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

package org.openmetadata.service.mdm.model;

import java.util.List;

/** Ordered data-grading levels, lowest first. The Chinese names are the persisted tag values. */
public final class Levels {
  public static final List<String> LEVELS = List.of("一般1", "一般2", "一般3", "一般4", "重要", "核心");

  private Levels() {}

  public static int levelIndex(String level) {
    int index = LEVELS.indexOf(level);
    if (index < 0) {
      throw new IllegalArgumentException("unknown level " + level);
    }
    return index;
  }

  /** Returns the higher of two levels; a null side yields the other side. */
  public static String higher(String left, String right) {
    if (left == null) {
      return right;
    }
    if (right == null) {
      return left;
    }
    return levelIndex(left) >= levelIndex(right) ? left : right;
  }

  public static String lowerOne(String level) {
    return LEVELS.get(Math.max(0, levelIndex(level) - 1));
  }
}
