/*
 *  Copyright 2026 Collate.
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

import arEG from 'antd/es/locale/ar_EG';
import deDE from 'antd/es/locale/de_DE';
import enUS from 'antd/es/locale/en_US';
import esES from 'antd/es/locale/es_ES';
import faIR from 'antd/es/locale/fa_IR';
import frFR from 'antd/es/locale/fr_FR';
import heIL from 'antd/es/locale/he_IL';
import jaJP from 'antd/es/locale/ja_JP';
import koKR from 'antd/es/locale/ko_KR';
import nlNL from 'antd/es/locale/nl_NL';
import ptBR from 'antd/es/locale/pt_BR';
import ptPT from 'antd/es/locale/pt_PT';
import ruRU from 'antd/es/locale/ru_RU';
import svSE from 'antd/es/locale/sv_SE';
import thTH from 'antd/es/locale/th_TH';
import trTR from 'antd/es/locale/tr_TR';
import zhCN from 'antd/es/locale/zh_CN';
import zhTW from 'antd/es/locale/zh_TW';
import moment from 'moment';
import { SupportedLocales } from './LocalUtil.interface';

import 'moment/locale/ar';
import 'moment/locale/de';
import 'moment/locale/es';
import 'moment/locale/fa';
import 'moment/locale/fr';
import 'moment/locale/he';
import 'moment/locale/ja';
import 'moment/locale/ko';
import 'moment/locale/nl';
import 'moment/locale/pt';
import 'moment/locale/pt-br';
import 'moment/locale/ru';
import 'moment/locale/sv';
import 'moment/locale/th';
import 'moment/locale/tr';
import 'moment/locale/zh-cn';
import 'moment/locale/zh-tw';

const ANTD_LOCALES: Record<string, typeof enUS> = {
  [SupportedLocales.English]: enUS,
  [SupportedLocales.한국어]: koKR,
  [SupportedLocales.Français]: frFR,
  [SupportedLocales.简体中文]: zhCN,
  [SupportedLocales.繁體中文]: zhTW,
  [SupportedLocales.日本語]: jaJP,
  [SupportedLocales['Português (Brasil)']]: ptBR,
  [SupportedLocales['Português (Portugal)']]: ptPT,
  [SupportedLocales.Español]: esES,
  [SupportedLocales.Русский]: ruRU,
  [SupportedLocales.Deutsch]: deDE,
  [SupportedLocales.Hebrew]: heIL,
  [SupportedLocales.Nederlands]: nlNL,
  [SupportedLocales.Persian]: faIR,
  [SupportedLocales.Thai]: thTH,
  [SupportedLocales.Türkçe]: trTR,
  [SupportedLocales.العربية]: arEG,
  [SupportedLocales.Svenska]: svSE,
};

const MOMENT_LOCALES: Record<string, string> = {
  [SupportedLocales.English]: 'en',
  [SupportedLocales.한국어]: 'ko',
  [SupportedLocales.Français]: 'fr',
  [SupportedLocales.简体中文]: 'zh-cn',
  [SupportedLocales.繁體中文]: 'zh-tw',
  [SupportedLocales.日本語]: 'ja',
  [SupportedLocales['Português (Brasil)']]: 'pt-br',
  [SupportedLocales['Português (Portugal)']]: 'pt',
  [SupportedLocales.Español]: 'es',
  [SupportedLocales.Русский]: 'ru',
  [SupportedLocales.Deutsch]: 'de',
  [SupportedLocales.Hebrew]: 'he',
  [SupportedLocales.Nederlands]: 'nl',
  [SupportedLocales.Persian]: 'fa',
  [SupportedLocales.Thai]: 'th',
  [SupportedLocales.Türkçe]: 'tr',
  [SupportedLocales.العربية]: 'ar',
  [SupportedLocales.Svenska]: 'sv',
};

export const getAntdLocale = (language?: string): typeof enUS =>
  ANTD_LOCALES[language ?? ''] ?? enUS;

export const syncMomentLocale = (language?: string): void => {
  moment.locale(MOMENT_LOCALES[language ?? ''] ?? 'en');
};
