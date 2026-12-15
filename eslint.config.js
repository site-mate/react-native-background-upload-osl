const { fixupConfigRules } = require('@eslint/compat');
const reactNativeConfig = require('@react-native/eslint-config/flat');
const unusedImports = require('eslint-plugin-unused-imports');

// @react-native/eslint-config and some of its plugins only declare ESLint 8 and 9
module.exports = [
  { ignores: ['example/**', 'lib/**'] },
  ...fixupConfigRules(reactNativeConfig),
  {
    files: ['**/*.ts', '**/*.tsx'],
    languageOptions: {
      parserOptions: {
        tsconfigRootDir: __dirname,
      },
    },
  },
  {
    plugins: { 'unused-imports': unusedImports },
    rules: {
      'unused-imports/no-unused-imports': 'error',
    },
  },
];
