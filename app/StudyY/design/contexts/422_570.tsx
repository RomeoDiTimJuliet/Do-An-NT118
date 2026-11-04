const assetPathPrefix = "https://www.figma.com/api/mcp/asset/46d5ab49-0087-448c-ab7f-582307ba3668";
const imgIconChevronLeft = `${assetPathPrefix}/d1a70.svg`;
const imgIllustrationRecoveryEnvelope = `${assetPathPrefix}/fb633.svg`;

export default function Screen103QuenMtKhu() {
  return (
    <div className="bg-[#f6f8fd] overflow-clip relative rounded-[28px] size-full" data-node-id="422:570" data-name="SCREEN 1 | 03 • Quên mật khẩu">
      <p className="[word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[24px] text-[#19243e] text-[13px] top-[10px] w-[65px]" data-node-id="422:571" style={{ fontVariationSettings: '"wdth" 100' }}>
        9:41
      </p>
      <div className="absolute left-[30.5px] size-[20px] top-[59px]" data-node-id="422:572" data-name="Icon / chevron-left">
        <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconChevronLeft} />
      </div>
      <p className="[word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[60px] text-[#19243e] text-[22px] top-[54px] w-[302px]" data-node-id="422:574" style={{ fontVariationSettings: '"wdth" 100' }}>
        Quên mật khẩu
      </p>
      <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[24px] text-[12px] text-[color:var(--color\/text\/muted,#5f6b84)] top-[94px] w-[342px]" data-node-id="422:575" style={{ fontVariationSettings: '"wdth" 100' }}>
        Xác thực qua email / OTP
      </p>
      <div className="absolute bg-[#edebff] left-[111px] rounded-[31px] size-[170px] top-[147px]" data-node-id="422:576" data-name="Illustration" />
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[197.5px] text-[#19243e] text-[22px] text-center top-[350px] w-[319px]" data-node-id="422:577" style={{ fontVariationSettings: '"wdth" 100' }}>
        Khôi phục tài khoản
      </p>
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[196.5px] text-[13px] text-[color:var(--color\/text\/muted,#5f6b84)] text-center top-[389px] w-[323px]" data-node-id="422:578" style={{ fontVariationSettings: '"wdth" 100' }}>
        Nhập email hoặc số điện thoại để nhận mã xác thực
      </p>
      <p className="[word-break:break-word] absolute font-['Roboto:Medium'] font-medium leading-[normal] left-[24px] text-[12px] text-[color:var(--color\/text\/muted,#5f6b84)] top-[471px] w-[345px]" data-node-id="422:579" style={{ fontVariationSettings: '"wdth" 100' }}>
        Email / Số điện thoại
      </p>
      <div className="absolute bg-white border border-[#e5eaf3] border-solid h-[48px] left-[24px] rounded-[13px] top-[492px] w-[345px]" data-node-id="422:580" data-name="Input / Email / Số điện thoại" />
      <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[39px] text-[#19243e] text-[14px] top-[509px] w-[315px]" data-node-id="422:581" style={{ fontVariationSettings: '"wdth" 100' }}>
        nguyen.dd@example.com
      </p>
      <div className="absolute bg-[#6158ef] h-[48px] left-[24px] rounded-[14px] top-[572px] w-[345px]" data-node-id="422:582" data-name="CTA / Gửi mã xác thực" />
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[196.5px] text-[14px] text-center text-white top-[586.5px] w-[329px]" data-node-id="422:583" style={{ fontVariationSettings: '"wdth" 100' }}>
        Gửi mã xác thực
      </p>
      <a className="-translate-x-1/2 [word-break:break-word] absolute block cursor-pointer font-['Roboto:Medium'] font-medium leading-[0] left-[199.5px] text-[#6158ef] text-[14px] text-center top-[648px] w-[209px]" data-node-id="422:584" style={{ fontVariationSettings: '"wdth" 100' }}>
        <p className="leading-[normal] whitespace-pre-wrap">{`‹  Quay lại đăng nhập`}</p>
      </a>
      <a className="absolute bg-[rgba(255,255,255,0)] block cursor-pointer h-[48px] left-[24px] top-[572px] w-[345px]" data-node-id="422:585" data-name="PROTOTYPE / Verify OTP" />
      <a className="absolute bg-[rgba(255,255,255,0)] block cursor-pointer left-[13px] size-[48px] top-[44.5px]" data-node-id="422:586" data-name="PROTOTYPE / Quay lại đăng nhập" />
      <div className="absolute h-[76px] left-[148px] top-[183px] w-[96px]" data-node-id="422:587" data-name="Illustration / recovery envelope">
        <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIllustrationRecoveryEnvelope} />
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
