import { Link } from 'react-router-dom';
import { BRAND } from '../../lib/brand';

const groups = [
  { title: '产品', links: ['全部项目', '毕业设计', '课程设计', '定制开发'] },
  { title: '服务', links: ['需求评估', '源码交付', '部署指导', '售后支持'] },
  { title: '关于我们', links: ['公司介绍', '联系方式', '服务条款', '隐私说明'] },
];

export default function Footer() {
  return (
    <footer className="mt-20 border-t border-white/[0.06] bg-black/20 py-12">
      <div className="mx-auto w-[min(1240px,calc(100%-32px))]">
        <div className="market-panel rounded-[24px] p-8">
          <div className="grid gap-10 lg:grid-cols-[1.2fr_2fr_1fr]">
            <div>
              <div className="text-lg font-black text-white">{BRAND.name}</div>
              <p className="mt-3 max-w-sm text-sm leading-6 text-white/56">
                高质量项目源码、毕业设计与课程设计服务。先沟通需求，再确认范围，最后交付可运行的完整项目。
              </p>
              <div className="mt-5 flex gap-2">
                {['WX', 'QQ', 'GH'].map((item) => (
                  <span key={item} className="flex h-9 w-9 items-center justify-center rounded-xl border border-white/10 bg-white/[0.04] text-xs font-bold text-white/64">
                    {item}
                  </span>
                ))}
              </div>
            </div>

            <div className="grid gap-6 sm:grid-cols-3">
              {groups.map((group) => (
                <div key={group.title}>
                  <h3 className="text-sm font-bold text-white">{group.title}</h3>
                  <div className="mt-4 space-y-3">
                    {group.links.map((link) => (
                      <Link key={link} to="/projects" className="block text-sm text-white/52 transition hover:text-white">
                        {link}
                      </Link>
                    ))}
                  </div>
                </div>
              ))}
            </div>

            <div>
              <h3 className="text-sm font-bold text-white">联系我们</h3>
              <div className="mt-4 space-y-2 text-sm text-white/56">
                <div>微信：{BRAND.wechat}</div>
                <div>邮箱：{BRAND.contactEmail}</div>
                <div>电话：{BRAND.contactPhone}</div>
                <div>时间：9:00-18:00</div>
              </div>
            </div>
          </div>

          <div className="mt-8 flex flex-col gap-3 border-t border-white/[0.06] pt-6 text-xs text-white/38 sm:flex-row sm:items-center sm:justify-between">
            <span>Copyright © {new Date().getFullYear()} {BRAND.nameEn}. All rights reserved.</span>
            <span>Design system: dark market / high contrast / product first</span>
          </div>
        </div>
      </div>
    </footer>
  );
}
