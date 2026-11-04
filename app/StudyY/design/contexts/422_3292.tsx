const assetPathPrefix = "https://www.figma.com/api/mcp/asset/ac0988c7-0ecc-489b-a3ca-50254eb40056";
const imgIconChevronLeft = `${assetPathPrefix}/d1a70.svg`;

export default function Screen508DanhSachChn() {
  return (
    <div className="bg-[#f6f8fd] overflow-clip relative rounded-[28px] size-full" data-node-id="422:3292" data-name="SCREEN 5 | 08 • Danh sách chặn">
      <p className="[word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[24px] text-[#19243e] text-[13px] top-[10px] w-[65px]" data-node-id="422:3293" style={{ fontVariationSettings: '"wdth" 100' }}>
        9:41
      </p>
      <div className="absolute left-[30.5px] size-[20px] top-[59px]" data-node-id="422:3294" data-name="Icon / chevron-left">
        <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconChevronLeft} />
      </div>
      <button className="absolute bg-[rgba(255,255,255,0)] block cursor-pointer left-[13px] size-[48px] top-[44.5px]" data-node-id="422:3296" data-name="PROTOTYPE / Back về Chi tiết phòng" />
      <p className="[word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[60px] text-[#19243e] text-[22px] top-[54px] whitespace-nowrap" data-node-id="422:3297" style={{ fontVariationSettings: '"wdth" 100' }}>
        Danh sách chặn
      </p>
      <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[60px] text-[#5f6b84] text-[12px] top-[94px] whitespace-nowrap" data-node-id="422:3298" style={{ fontVariationSettings: '"wdth" 100' }}>
        Danh sách những người bị chặn khỏi nhóm
      </p>
      <div className="-translate-x-1/2 -translate-y-1/2 [word-break:break-word] absolute flex flex-col font-['Roboto:SemiBold'] font-semibold h-[48px] justify-center leading-[0] left-[196.5px] text-[#475469] text-[16px] text-center top-[426px] w-[345px]" data-node-id="422:3299" style={{ fontVariationSettings: '"wdth" 100' }}>
        <p className="leading-[normal]">Hiện tại chưa có ai bị chặn khỏi nhóm.</p>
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
