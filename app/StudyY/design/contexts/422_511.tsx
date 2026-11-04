const assetPathPrefix = "https://www.figma.com/api/mcp/asset/9ef9e54f-c840-493a-9d3c-c134751a0f50";
const imgStateClosed = `${assetPathPrefix}/0ee82.svg`;
const imgStateOpen = `${assetPathPrefix}/16cd3.svg`;
const imgBrandStudyYMark = `${assetPathPrefix}/1ee3b.png`;

type ComponentEyeToggleProps = {
  className?: string;
  state?: boolean;
};

function ComponentEyeToggle({ className, state = false }: ComponentEyeToggleProps) {
  const isState = state;
  return (
    <button className={className || "block relative size-[24px]"} id={isState ? "node-422_5674" : "node-422_5669"}>
      <img alt="" className="absolute block inset-0 max-w-none size-full" src={isState ? imgStateOpen : imgStateClosed} />
    </button>
  );
}

export default function Screen101DangNhp() {
  return (
    <div className="bg-[#f6f8fd] overflow-clip relative rounded-[28px] size-full" data-node-id="422:511" data-name="SCREEN 1 | 01 • Đăng nhập">
      <p className="[word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[24px] text-[#19243e] text-[13px] top-[10px] w-[65px]" data-node-id="422:512" style={{ fontVariationSettings: '"wdth" 100' }}>
        9:41
      </p>
      <p className="[word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[24px] text-[#19243e] text-[22px] top-[54px] w-[302px]" data-node-id="422:513" style={{ fontVariationSettings: '"wdth" 100' }}>
        Đăng nhập
      </p>
      <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[24px] text-[12px] text-[color:var(--color\/text\/muted,#5f6b84)] top-[94px] w-[342px]" data-node-id="422:514" style={{ fontVariationSettings: '"wdth" 100' }}>
        Email / SĐT • Google
      </p>
      <div className="absolute bg-[#6158ef] h-[185px] left-0 top-[122px] w-[393px]" data-node-id="422:515" data-name="Hero" />
      <div className="[word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[0] left-[28px] text-[31px] text-white top-[162px] w-[335px]" data-node-id="422:516" style={{ fontVariationSettings: '"wdth" 100' }}>
        <p className="leading-[normal] mb-0">Học tập hiệu quả</p>
        <p className="leading-[normal]">cùng StudyY</p>
      </div>
      <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[28px] text-[#e5e1ff] text-[13px] top-[273px] w-[333px]" data-node-id="422:517" style={{ fontVariationSettings: '"wdth" 100' }}>
        Đăng nhập để tiếp tục
      </p>
      <p className="[word-break:break-word] absolute font-['Roboto:Medium'] font-medium leading-[normal] left-[24px] text-[12px] text-[color:var(--color\/text\/muted,#5f6b84)] top-[342px] w-[345px]" data-node-id="422:518" style={{ fontVariationSettings: '"wdth" 100' }}>
        Email / Số điện thoại
      </p>
      <div className="absolute bg-white border border-[#e5eaf3] border-solid h-[48px] left-[24px] rounded-[13px] top-[363px] w-[345px]" data-node-id="422:519" data-name="Input / Email / Số điện thoại" />
      <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[39px] text-[#19243e] text-[14px] top-[380px] w-[315px]" data-node-id="422:520" style={{ fontVariationSettings: '"wdth" 100' }}>
        Nhập email hoặc số điện thoại
      </p>
      <p className="[word-break:break-word] absolute font-['Roboto:Medium'] font-medium leading-[normal] left-[24px] text-[12px] text-[color:var(--color\/text\/muted,#5f6b84)] top-[427px] w-[345px]" data-node-id="422:521" style={{ fontVariationSettings: '"wdth" 100' }}>
        Mật khẩu
      </p>
      <div className="absolute bg-white border border-[#e5eaf3] border-solid h-[48px] left-[24px] overflow-clip rounded-[13px] top-[448px] w-[345px]" data-node-id="422:522" data-name="Input / Mật khẩu">
        <ComponentEyeToggle className="absolute block cursor-pointer left-[306px] size-[24px] top-[11px]" />
      </div>
      <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[39px] text-[#19243e] text-[14px] top-[465px] w-[260px]" data-node-id="422:524" style={{ fontVariationSettings: '"wdth" 100' }}>
        ••••••••
      </p>
      <p className="-translate-x-full [word-break:break-word] absolute font-['Roboto:Medium'] font-medium leading-[normal] left-[364px] text-[#6158ef] text-[12px] text-right top-[511px] w-[128px]" data-node-id="422:525" style={{ fontVariationSettings: '"wdth" 100' }}>
        Quên mật khẩu?
      </p>
      <div className="absolute bg-[#6158ef] h-[48px] left-[24px] rounded-[14px] top-[554px] w-[345px]" data-node-id="422:526" data-name="CTA / Đăng nhập" />
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[196.5px] text-[14px] text-center text-white top-[568.5px] w-[329px]" data-node-id="422:527" style={{ fontVariationSettings: '"wdth" 100' }}>
        Đăng nhập
      </p>
      <div className="absolute bg-white h-[48px] left-[24px] rounded-[14px] top-[620px] w-[345px]" data-node-id="422:528" data-name="CTA / G  Tiếp tục với Google" />
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[196.5px] text-[#19243e] text-[14px] text-center top-[634.5px] w-[329px] whitespace-pre-wrap" data-node-id="422:529" style={{ fontVariationSettings: '"wdth" 100' }}>{`G  Tiếp tục với Google`}</p>
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Medium'] font-medium leading-[normal] left-[202px] text-[#6158ef] text-[14px] text-center top-[712px] w-[260px] whitespace-pre-wrap" data-node-id="422:530" style={{ fontVariationSettings: '"wdth" 100' }}>{`Chưa có tài khoản?  Đăng ký ngay`}</p>
      <a className="absolute bg-[rgba(255,255,255,0)] block cursor-pointer h-[48px] left-[24px] top-[554px] w-[345px]" data-node-id="422:531" data-name="PROTOTYPE / Login -> Home" />
      <a className="absolute bg-[rgba(255,255,255,0)] block cursor-pointer h-[48px] left-[236px] top-[499px] w-[128px]" data-node-id="422:532" data-name="PROTOTYPE / Forgot password" />
      <a className="absolute bg-[rgba(255,255,255,0)] block cursor-pointer h-[48px] left-[72px] top-[703.5px] w-[260px]" data-node-id="422:533" data-name="PROTOTYPE / Register" />
      <div className="absolute h-[42px] left-[313px] top-[44px] w-[56px]" data-node-id="422:534" data-name="Brand / StudyY mark">
        <img alt="" className="absolute inset-0 max-w-none object-cover pointer-events-none size-full" src={imgBrandStudyYMark} />
      </div>
    </div>
  );
}
SUPER CRITICAL: The generated React+Tailwind code MUST be converted to match the target project's technology stack and styling system.
1. Analyze the target codebase to identify: technology stack, styling approach, component patterns, and design tokens
2. Convert React syntax to the target framework/library
3. Transform all Tailwind classes to the target styling system while preserving exact visual design
4. Follow the project's existing patterns and conventions
DO NOT install any Tailwind as a dependency unless the user instructs you to do so.

Node ids have been added to the code as data attributes, e.g. `data-node-id="1:2"`.
The generated code contains image and SVG URL constants, e.g. const image = `${assetPathPrefix}/<asset file name>`, where assetPathPrefix is declared once at the top of the code and every asset URL interpolates it. These URLs are temporary download sources and expire after 7 days. Download each asset into the project with curl -L, then replace its URL in the generated code with a reference to the downloaded asset. Never use the temporary URLs as runtime image sources.
