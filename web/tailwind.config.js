/** @type {import('tailwindcss').Config} */
export default {
  darkMode: 'class',
  content: ['./index.html', './src/**/*.{js,ts,jsx,tsx}'],
  theme: {
    extend: {
      colors: {
        navy: {
          950: '#071527',
          900: '#0B1F3A',
          800: '#132D52',
          700: '#1C3F70',
        },
        gold: {
          600: '#B58D18',
          500: '#C9A227',
          400: '#D4AF37',
          soft: '#FEF7E0',
        },
        vault: {
          canvas: '#F4F6FA',
          canvasDark: '#08111F',
          cardDark: '#101D31',
          elevatedDark: '#162842',
          border: '#DCE3EE',
          borderDark: '#243B5A',
        },
      },
      fontFamily: {
        sans: ['Inter', 'system-ui', '-apple-system', 'Segoe UI', 'Roboto', 'sans-serif'],
      },
    },
  },
  plugins: [],
};
