const assetPathPrefix = "https://www.figma.com/api/mcp/asset/6b30bfbe-50eb-4cd8-8fe0-d52874dda973";
const imgIconChevronLeft = `${assetPathPrefix}/d1a70.svg`;
const imgIconReturnQuayLi = `${assetPathPrefix}/0d668.svg`;

export default function Screen305LtThDapAn() {
  return (
    <div className="bg-[#f6f8fd] overflow-clip relative rounded-[28px] size-full" data-node-id="422:963" data-name="SCREEN 3 | 05 • Lật thẻ / Đáp án">
      <p className="[word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[24px] text-[#19243e] text-[13px] top-[10px] w-[65px]" data-node-id="422:964" style={{ fontVariationSettings: '"wdth" 100' }}>
        9:41
      </p>
      <div className="absolute left-[30.5px] size-[20px] top-[59px]" data-node-id="422:965" data-name="Icon / chevron-left">
        <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconChevronLeft} />
      </div>
      <div className="absolute bg-[#e3f7f1] h-[26px] left-[129px] overflow-clip rounded-[13px] top-[54px] w-[135px]" data-node-id="422:967" data-name="Pill MẶT SAU · THẺ 01">
        <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Medium'] font-medium leading-[normal] left-[67.5px] text-[#6158ef] text-[11px] text-center top-[6px] w-[129px]" data-node-id="422:968" style={{ fontVariationSettings: '"wdth" 100' }}>
          THẺ 01 / 40
        </p>
      </div>
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Medium'] font-medium leading-[normal] left-[195.5px] text-[#15b597] text-[11px] text-center top-[157px] w-[143px]" data-node-id="422:969" style={{ fontVariationSettings: '"wdth" 100' }}>
        THẺ 01 / 40
      </p>
      <div className="absolute bg-white border border-[#e5eaf3] border-solid h-[553px] left-[24px] rounded-[23px] top-[100px] w-[345px]" data-node-id="422:970" data-name="Definition" />
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[194px] text-[#19243e] text-[27px] text-center top-[270px] w-[278px]" data-node-id="422:971" style={{ fontVariationSettings: '"wdth" 100' }}>
        Photosynthesis
      </p>
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[195px] text-[#6158ef] text-[23px] text-center top-[318px] w-[280px]" data-node-id="422:972" style={{ fontVariationSettings: '"wdth" 100' }}>
        Quang hợp
      </p>
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[198px] text-[16px] text-[color:var(--color\/text\/muted,#5f6b84)] text-center top-[370px] w-[294px]" data-node-id="422:973" style={{ fontVariationSettings: '"wdth" 100' }}>
        Quá trình thực vật chuyển đổi năng lượng ánh sáng thành năng lượng hóa học.
      </p>
      <div className="absolute bg-[#fcecf1] h-[48px] left-[24px] overflow-clip rounded-[14px] top-[703px] w-[165px]" data-node-id="422:974" data-name="CTA / Cần ôn lại">
        <a className="absolute bg-[rgba(255,255,255,0)] block cursor-pointer h-[48px] left-0 top-0 w-[165px]" data-node-id="422:975" data-name="PROTOTYPE / Học lại" />
      </div>
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[106.5px] text-[#e45468] text-[16px] text-center top-[719px] w-[149px]" data-node-id="422:976" style={{ fontVariationSettings: '"wdth" 100' }}>
        Cần ôn lại
      </p>
      <a className="absolute bg-[#15b597] block cursor-pointer h-[48px] left-[204px] rounded-[14px] top-[703px] w-[165px]" data-node-id="422:977" data-name="CTA / Đã thuộc" />
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[286.5px] text-[16px] text-center text-white top-[719px] w-[149px]" data-node-id="422:978" style={{ fontVariationSettings: '"wdth" 100' }}>
        Đã thuộc
      </p>
      <button className="absolute bg-[rgba(255,255,255,0)] block cursor-pointer left-[13px] size-[48px] top-[44.5px]" data-node-id="422:979" data-name="PROTOTYPE / Back về module" />
      <div className="absolute h-[20px] left-[341.5px] top-[59px] w-[22px]" data-node-id="422:980" data-name="Icon / return (Quay lại)">
        <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconReturnQuayLi} />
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
