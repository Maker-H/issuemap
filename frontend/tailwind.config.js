/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{ts,tsx}'],
  theme: {
    extend: {
      fontFamily: {
        sans: ['Pretendard', 'system-ui', 'sans-serif'],
        serif: ['"Noto Serif KR"', 'serif'],
      },
      colors: {
        ink: {
          900: '#1a1a1a',
          700: '#333333',
          500: '#666666',
          300: '#cccccc',
        },
        accent: {
          DEFAULT: '#9a3b2a',
          50: '#fdf3ef',
        },
      },
      maxWidth: {
        essay: '720px',
      },
    },
  },
  plugins: [],
};
