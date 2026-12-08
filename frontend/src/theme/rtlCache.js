// src/theme/rtlCache.js
import createCache from '@emotion/cache';
import { prefixer } from 'stylis';
import rtlPlugin from 'stylis-plugin-rtl';

/**
 * Emotion cache that flips every generated style rule for right-to-left.
 *
 * Passing stylisPlugins replaces Emotion's defaults, so the prefixer has to be
 * listed explicitly or vendor prefixing is lost.
 */
const rtlCache = createCache({
  key: 'muirtl',
  stylisPlugins: [prefixer, rtlPlugin],
});

export default rtlCache;
