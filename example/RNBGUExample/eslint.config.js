const {fixupConfigRules} = require('@eslint/compat');
const reactNativeConfig = require('@react-native/eslint-config/flat');
const espree = require('espree');

// @react-native/eslint-config and some of its plugins only declare ESLint 8 and 9
module.exports = [
  {ignores: ['android/**', 'ios/**', 'vendor/**']},
  ...fixupConfigRules(reactNativeConfig),
  {
    // @babel/eslint-parser 7 has no ESLint 10 support, and these JS files are plain config with no Flow
    files: ['**/*.js', '**/*.jsx'],
    languageOptions: {parser: espree},
  },
  {
    files: ['**/*.ts', '**/*.tsx'],
    languageOptions: {
      parserOptions: {
        tsconfigRootDir: __dirname,
      },
    },
  },
  {
    rules: {
      curly: ['off', 'multi-or-nest', 'consistent'],
      'react-native/no-inline-styles': 'off',
    },
  },
];
