const assetPathPrefix = "https://www.figma.com/api/mcp/asset/af8fc243-51a8-4815-ac0e-0b078269ca17";
const imgCheckedTrue = `${assetPathPrefix}/73803.svg`;
const imgStateClosed = `${assetPathPrefix}/0ee82.svg`;
const imgStateOpen = `${assetPathPrefix}/16cd3.svg`;
const imgIconBack = `${assetPathPrefix}/6b743.svg`;

type ComponentCheckboxProps = {
  className?: string;
  checked?: boolean;
};

function ComponentCheckbox({ className, checked = false }: ComponentCheckboxProps) {
  const isChecked = checked;
  return (
    <button className={className || `block relative size-[18px] ${isChecked ? "" : "bg-white border-[#cbd5e1] border-[1.5px] border-solid rounded-[4px]"}`} id={isChecked ? "node-422_3474" : "node-422_3473"}>
      {isChecked && <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgCheckedTrue} />}
    </button>
  );
}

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

export default function Screen102DangKyTaiKhon() {
  return (
    <div className="bg-[#f6f8fd] overflow-clip relative rounded-[28px] size-full" data-node-id="422:535" data-name="SCREEN 1 | 02 • Đăng ký tài khoản">
      <p className="[word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[24px] text-[#19243e] text-[13px] top-[10px] w-[65px]" data-node-id="422:536" style={{ fontVariationSettings: '"wdth" 100' }}>
        9:41
      </p>
      <p className="[word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[56px] text-[#19243e] text-[22px] top-[54px] w-[302px]" data-node-id="422:537" style={{ fontVariationSettings: '"wdth" 100' }}>
        Đăng ký tài khoản
      </p>
      <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[24px] text-[12px] text-[color:var(--color\/text\/muted,#5f6b84)] top-[94px] w-[342px]" data-node-id="422:538" style={{ fontVariationSettings: '"wdth" 100' }}>
        Tạo tài khoản mới
      </p>
      <p className="[word-break:break-word] absolute font-['Roboto:Medium'] font-medium leading-[normal] left-[24px] text-[12px] text-[color:var(--color\/text\/muted,#5f6b84)] top-[246px] w-[345px]" data-node-id="422:539" style={{ fontVariationSettings: '"wdth" 100' }}>
        Email
      </p>
      <div className="absolute bg-white border border-[#e5eaf3] border-solid h-[48px] left-[24px] rounded-[13px] top-[267px] w-[345px]" data-node-id="422:540" data-name="Input / Email" />
      <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[39px] text-[#19243e] text-[14px] top-[284px] w-[315px]" data-node-id="422:541" style={{ fontVariationSettings: '"wdth" 100' }}>
        email@example.com
      </p>
      <p className="[word-break:break-word] absolute font-['Roboto:Medium'] font-medium leading-[normal] left-[24px] text-[12px] text-[color:var(--color\/text\/muted,#5f6b84)] top-[326px] w-[345px]" data-node-id="422:542" style={{ fontVariationSettings: '"wdth" 100' }}>
        Số điện thoại
      </p>
      <div className="absolute bg-white border border-[#e5eaf3] border-solid h-[48px] left-[24px] rounded-[13px] top-[347px] w-[345px]" data-node-id="422:543" data-name="Input / Số điện thoại" />
      <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[39px] text-[#19243e] text-[14px] top-[364px] w-[315px]" data-node-id="422:544" style={{ fontVariationSettings: '"wdth" 100' }}>
        (+84) 9xx xxx xxx
      </p>
      <p className="[word-break:break-word] absolute font-['Roboto:Medium'] font-medium leading-[normal] left-[24px] text-[12px] text-[color:var(--color\/text\/muted,#5f6b84)] top-[406px] w-[345px]" data-node-id="422:545" style={{ fontVariationSettings: '"wdth" 100' }}>
        Mật khẩu
      </p>
      <div className="absolute bg-white border border-[#e5eaf3] border-solid h-[48px] left-[24px] overflow-clip rounded-[13px] top-[427px] w-[345px]" data-node-id="422:546" data-name="Input / Mật khẩu">
        <ComponentEyeToggle className="absolute block cursor-pointer left-[306px] size-[24px] top-[11px]" />
      </div>
      <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[39px] text-[#19243e] text-[14px] top-[444px] w-[260px]" data-node-id="422:548" style={{ fontVariationSettings: '"wdth" 100' }}>
        Nhập mật khẩu
      </p>
      <p className="[word-break:break-word] absolute font-['Roboto:Medium'] font-medium leading-[normal] left-[24px] text-[12px] text-[color:var(--color\/text\/muted,#5f6b84)] top-[486px] w-[345px]" data-node-id="422:549" style={{ fontVariationSettings: '"wdth" 100' }}>
        Nhập lại mật khẩu
      </p>
      <div className="absolute bg-white border border-[#e5eaf3] border-solid h-[48px] left-[24px] overflow-clip rounded-[13px] top-[507px] w-[345px]" data-node-id="422:550" data-name="Input / Nhập lại mật khẩu">
        <ComponentEyeToggle className="absolute block cursor-pointer left-[306px] size-[24px] top-[11px]" />
      </div>
      <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[39px] text-[#19243e] text-[14px] top-[524px] w-[260px]" data-node-id="422:552" style={{ fontVariationSettings: '"wdth" 100' }}>
        Nhập lại mật khẩu
      </p>
      <div className="absolute bg-[#6158ef] h-[48px] left-[24px] rounded-[14px] top-[640px] w-[345px]" data-node-id="422:553" data-name="CTA / Tạo tài khoản" />
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[196.5px] text-[14px] text-center text-white top-[654.5px] w-[329px]" data-node-id="422:554" style={{ fontVariationSettings: '"wdth" 100' }}>
        Tạo tài khoản
      </p>
      <a className="-translate-x-1/2 [word-break:break-word] absolute block cursor-pointer font-['Roboto:Medium'] font-medium leading-[0] left-[206px] text-[#6158ef] text-[14px] text-center top-[718px] w-[280px]" data-node-id="422:555" style={{ fontVariationSettings: '"wdth" 100' }}>
        <p className="leading-[normal]">Đã có tài khoản? Đăng nhập</p>
      </a>
      <a className="absolute bg-[rgba(255,255,255,0)] block cursor-pointer h-[50px] left-[24px] top-[640px] w-[345px]" data-node-id="422:556" data-name="PROTOTYPE / Create account complete" />
      <a className="absolute bg-[rgba(255,255,255,0)] block cursor-pointer left-[13px] size-[48px] top-[44.5px]" data-node-id="422:557" data-name="PROTOTYPE / Quay lại đăng nhập" />
      <p className="[word-break:break-word] absolute font-['Roboto:Medium'] font-medium h-[14px] leading-[normal] left-[24px] text-[#5e6b85] text-[12px] top-[150px] w-[164px]" data-node-id="422:558" style={{ fontVariationSettings: '"wdth" 100' }}>
        Họ
      </p>
      <div className="absolute bg-white border border-[#e5ebf5] border-solid h-[48px] left-[24px] rounded-[14px] top-[171px] w-[164px]" data-node-id="422:559" data-name="Input / Họ" />
      <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal h-[16px] leading-[normal] left-[39px] text-[#1a243d] text-[14px] top-[187px] w-[134px]" data-node-id="422:560" style={{ fontVariationSettings: '"wdth" 100' }}>
        Đoàn
      </p>
      <p className="[word-break:break-word] absolute font-['Roboto:Medium'] font-medium h-[14px] leading-[normal] left-[205px] text-[#5e6b85] text-[12px] top-[150px] w-[164px]" data-node-id="422:561" style={{ fontVariationSettings: '"wdth" 100' }}>
        Tên đệm và tên
      </p>
      <div className="absolute bg-white border border-[#e5ebf5] border-solid h-[48px] left-[205px] rounded-[14px] top-[171px] w-[164px]" data-node-id="422:562" data-name="Input / Tên đệm và tên" />
      <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal h-[16px] leading-[normal] left-[220px] text-[#1a243d] text-[14px] top-[187px] w-[134px]" data-node-id="422:563" style={{ fontVariationSettings: '"wdth" 100' }}>
        Đăng Nguyên
      </p>
      <div className="absolute content-stretch flex gap-[10px] items-center left-[24px] overflow-clip top-[588px]" data-node-id="422:564" data-name="Row / Đồng ý điều khoản">
        <ComponentCheckbox className="bg-white block border-[#cbd5e1] border-[1.5px] border-solid cursor-pointer relative rounded-[4px] shrink-0 size-[18px]" />
        <p className="[word-break:break-word] font-['Roboto:Regular'] font-normal leading-[0] relative shrink-0 text-[#64748b] text-[12px] whitespace-nowrap" data-node-id="422:566" style={{ fontVariationSettings: '"wdth" 100' }}>
          <span className="leading-[normal]">{`Tôi đồng ý với `}</span>
          <span className="[text-decoration-skip-ink:none] [text-underline-position:from-font] decoration-from-font decoration-solid font-['Roboto:Medium'] font-medium leading-[normal] text-[#6158ef] underline" style={{ fontVariationSettings: '"wdth" 100' }}>
            Điều khoản sử dụng
          </span>
          <span className="leading-[normal]">{` và `}</span>
          <span className="[text-decoration-skip-ink:none] [text-underline-position:from-font] decoration-from-font decoration-solid font-['Roboto:Medium'] font-medium leading-[normal] text-[#6158ef] underline" style={{ fontVariationSettings: '"wdth" 100' }}>
            Chính sách bảo mật
          </span>
        </p>
      </div>
      <a className="absolute bg-[#d9d9d9] block cursor-pointer h-[28px] left-[124px] opacity-0 top-[582px] w-[112px]" data-node-id="422:567" data-name="PROTOTYPE / Link Điều khoản" />
      <a className="absolute bg-[#d9d9d9] block cursor-pointer h-[28px] left-[252px] opacity-0 top-[582px] w-[112px]" data-node-id="422:568" data-name="PROTOTYPE / Link Chính sách" />
      <div className="absolute h-[14px] left-[31px] top-[60px] w-[7px]" data-node-id="422:569" data-name="Icon / Back">
        <div className="absolute inset-[-6.43%_-12.86%]">
          <img alt="" className="block max-w-none size-full" src={imgIconBack} />
        </div>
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
