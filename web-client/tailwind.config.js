/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,ts,jsx,tsx}'],
  theme: {
    extend: {
      fontFamily: {
        sans: [
          '-apple-system',
          'BlinkMacSystemFont',
          '"PingFang SC"',
          '"Microsoft YaHei"',
          '"Segoe UI"',
          'Inter',
          'sans-serif',
        ],
      },
      colors: {
        ink: {
          DEFAULT: '#1d1d1f',
          soft: '#3a3a3c',
          muted: '#6e6e73',
          faint: '#86868b',
        },
        brand: {
          50: '#eef4ff',
          100: '#dce8ff',
          200: '#bcd2ff',
          300: '#8fb4ff',
          400: '#5b8cff',
          500: '#3b6bff',
          600: '#2554eb',
          700: '#1d42c4',
          800: '#1c399c',
          900: '#1c357c',
        },
        glass: {
          white: 'rgba(255,255,255,0.72)',
          edge: 'rgba(255,255,255,0.6)',
        },
        line: 'rgba(15,23,42,0.08)',
      },
      borderRadius: {
        xl: '14px',
        '2xl': '20px',
        '3xl': '28px',
        '4xl': '36px',
      },
      boxShadow: {
        glass: '0 8px 32px rgba(17,24,39,0.08), inset 0 1px 0 rgba(255,255,255,0.6)',
        'glass-lg': '0 24px 60px rgba(17,24,39,0.12), inset 0 1px 0 rgba(255,255,255,0.7)',
        soft: '0 2px 12px rgba(17,24,39,0.06)',
        lift: '0 20px 48px rgba(37,84,235,0.16)',
      },
      backdropBlur: {
        xs: '2px',
        glass: '20px',
      },
      keyframes: {
        float: {
          '0%,100%': { transform: 'translateY(0)' },
          '50%': { transform: 'translateY(-16px)' },
        },
        'fade-up': {
          '0%': { opacity: '0', transform: 'translateY(20px)' },
          '100%': { opacity: '1', transform: 'translateY(0)' },
        },
        shimmer: {
          '0%': { backgroundPosition: '-200% 0' },
          '100%': { backgroundPosition: '200% 0' },
        },
      },
      animation: {
        float: 'float 6s ease-in-out infinite',
        'fade-up': 'fade-up 0.6s cubic-bezier(0.4,0,0.2,1) both',
        shimmer: 'shimmer 2.5s linear infinite',
      },
    },
  },
  plugins: [],
};
