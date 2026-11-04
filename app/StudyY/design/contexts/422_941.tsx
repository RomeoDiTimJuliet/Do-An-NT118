const assetPathPrefix = "https://www.figma.com/api/mcp/asset/37f56a53-5d32-440e-9ae5-7aa8f2781932";
const imgIconChevronLeft = `${assetPathPrefix}/d1a70.svg`;
const imgEllipse = `${assetPathPrefix}/ddd4d.svg`;
const imgEllipse1 = `${assetPathPrefix}/ae279.svg`;
const imgEllipse2 = `${assetPathPrefix}/cf771.svg`;
const imgIconReturnQuayLi = `${assetPathPrefix}/0d668.svg`;

export default function Screen304FlashcardCoHinhnh() {
  return (
    <div className="bg-[#f6f8fd] overflow-clip relative rounded-[28px] size-full" data-node-id="422:941" data-name="SCREEN 3 | 04 • Flashcard có hình ảnh">
      <p className="[word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[24px] text-[#19243e] text-[13px] top-[10px] w-[65px]" data-node-id="422:942" style={{ fontVariationSettings: '"wdth" 100' }}>
        9:41
      </p>
      <div className="absolute left-[30.5px] size-[20px] top-[59px]" data-node-id="422:943" data-name="Icon / chevron-left">
        <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconChevronLeft} />
      </div>
      <div className="absolute bg-[#edebff] h-[26px] left-[129px] overflow-clip rounded-[13px] top-[54px] w-[135px]" data-node-id="422:945" data-name="Pill THẺ 01 / 40">
        <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Medium'] font-medium leading-[normal] left-[67.5px] text-[#6158ef] text-[11px] text-center top-[6px] w-[129px]" data-node-id="422:946" style={{ fontVariationSettings: '"wdth" 100' }}>
          THẺ 01 / 40
        </p>
      </div>
      <div className="absolute bg-white border border-[#e5eaf3] border-solid h-[553px] left-[24px] rounded-[24px] top-[100px] w-[345px]" data-node-id="422:947" data-name="Flashcard image slot" />
      <div className="absolute bg-[#d3eeda] h-[207px] left-[41px] rounded-[18px] top-[212px] w-[311px]" data-node-id="422:948" data-name="Photo background" />
      <div className="absolute left-[153px] size-[92px] top-[234px]" data-node-id="422:949" data-name="Ellipse">
        <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgEllipse} />
      </div>
      <div className="absolute bg-[#568c6e] h-[114px] left-[187px] rounded-[3px] top-[268px] w-[7px]" data-node-id="422:950" data-name="Rectangle" />
      <div className="absolute flex items-center justify-center left-[92.87px] size-[94.409px] top-[279px]" data-node-id="422:951">
        <div className="flex-none rotate-23">
          <div className="relative size-[72px]" data-name="Ellipse">
            <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgEllipse1} />
          </div>
        </div>
      </div>
      <div className="absolute flex items-center justify-center left-[206px] size-[78.407px] top-[267.07px]" data-node-id="422:952">
        <div className="-rotate-25 flex-none">
          <div className="relative size-[59px]" data-name="Ellipse">
            <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgEllipse2} />
          </div>
        </div>
      </div>
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[197.5px] text-[#19243e] text-[28px] text-center top-[470px] w-[289px]" data-node-id="422:953" style={{ fontVariationSettings: '"wdth" 100' }}>
        Photosynthesis
      </p>
      <div className="absolute bg-[#6158ef] h-[48px] left-[24px] overflow-clip rounded-[14px] top-[690px] w-[345px]" data-node-id="422:954" data-name="CTA / ↻  Lật thẻ">
        <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[172.5px] text-[14px] text-center text-white top-[16px] w-[329px] whitespace-pre-wrap" data-node-id="422:955" style={{ fontVariationSettings: '"wdth" 100' }}>{`↻  Lật thẻ`}</p>
      </div>
      <div className="absolute bg-[#edebff] h-[48px] left-[24px] overflow-clip rounded-[14px] top-[753px] w-[345px]" data-node-id="422:956" data-name="CTA / Thẻ tiếp theo →">
        <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[172.5px] text-[#6158ef] text-[14px] text-center top-[16px] w-[329px]" data-node-id="422:957" style={{ fontVariationSettings: '"wdth" 100' }}>
          Thẻ tiếp theo →
        </p>
      </div>
      <a className="absolute bg-[rgba(255,255,255,0)] block cursor-pointer h-[48px] left-[24px] top-[690px] w-[345px]" data-node-id="422:958" data-name="PROTOTYPE / Lật thẻ" />
      <button className="absolute bg-[rgba(255,255,255,0)] block cursor-pointer left-[13px] size-[48px] top-[44.5px]" data-node-id="422:959" data-name="PROTOTYPE / Back về module" />
      <div className="absolute h-[20px] left-[341.5px] top-[59px] w-[22px]" data-node-id="422:960" data-name="Icon / return (Quay lại)">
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
