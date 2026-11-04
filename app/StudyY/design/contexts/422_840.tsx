const assetPathPrefix = "https://www.figma.com/api/mcp/asset/d66f436c-a0e5-47db-a042-22e25dd262c7";
const imgIconChevronLeft = `${assetPathPrefix}/d1a70.svg`;
const imgIconClose = `${assetPathPrefix}/43261.svg`;
const imgIconImage = `${assetPathPrefix}/0bbc4.svg`;
const imgEllipse2 = `${assetPathPrefix}/6f10a.svg`;
const imgPrototypeBackVModule = `${assetPathPrefix}/48e63.svg`;
const imgPrototypeBackVModule1 = `${assetPathPrefix}/7a530.svg`;
const imgDividerMoTTh = `${assetPathPrefix}/23fc8.svg`;

export default function Screen302ToBFlashcard() {
  return (
    <div className="bg-[#f6f8fd] overflow-clip relative rounded-[28px] size-full" data-node-id="422:840" data-name="SCREEN 3 | 02 • Tạo bộ flashcard">
      <p className="[word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[24px] text-[#19243e] text-[13px] top-[10px] w-[65px]" data-node-id="422:841" style={{ fontVariationSettings: '"wdth" 100' }}>
        9:41
      </p>
      <div className="absolute left-[30.5px] size-[20px] top-[59px]" data-node-id="422:842" data-name="Icon / chevron-left">
        <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconChevronLeft} />
      </div>
      <p className="[word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[60px] text-[#19243e] text-[22px] top-[54px] w-[302px]" data-node-id="422:844" style={{ fontVariationSettings: '"wdth" 100' }}>
        Tạo bộ flashcard
      </p>
      <p className="[word-break:break-word] absolute font-['Roboto:Medium'] font-medium leading-[normal] left-[24px] text-[12px] text-[color:var(--color\/text\/muted,#5f6b84)] top-[155px] w-[345px]" data-node-id="422:845" style={{ fontVariationSettings: '"wdth" 100' }}>
        Tên bộ thẻ
      </p>
      <div className="absolute bg-white border border-[#e5eaf3] border-solid h-[48px] left-[24px] rounded-[13px] top-[176px] w-[345px]" data-node-id="422:846" data-name="Input / Tên bộ thẻ" />
      <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[39px] text-[#19243e] text-[14px] top-[193px] w-[315px]" data-node-id="422:847" style={{ fontVariationSettings: '"wdth" 100' }}>
        Ví dụ: Mạng máy tính cơ bản
      </p>
      <p className="[word-break:break-word] absolute font-['Roboto:Medium'] font-medium leading-[normal] left-[24px] text-[12px] text-[color:var(--color\/text\/muted,#5f6b84)] top-[235px] w-[345px]" data-node-id="422:848" style={{ fontVariationSettings: '"wdth" 100' }}>
        Mô tả
      </p>
      <div className="absolute bg-white border border-[#e5eaf3] border-solid h-[48px] left-[24px] rounded-[13px] top-[256px] w-[345px]" data-node-id="422:849" data-name="Input / Mô tả" />
      <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[39px] text-[#19243e] text-[14px] top-[273px] w-[315px]" data-node-id="422:850" style={{ fontVariationSettings: '"wdth" 100' }}>
        Nội dung / mục tiêu ôn tập
      </p>
      <div className="absolute bg-white border border-[#e5ebf5] border-solid h-[140px] left-[24px] overflow-clip rounded-[16px] top-[345px] w-[345px]" data-node-id="422:851" data-name="Card / Flashcard 1">
        <p className="[word-break:break-word] absolute font-['Roboto:Bold'] font-bold h-[18px] leading-[normal] left-[15px] text-[#1a243d] text-[14px] top-[9px] w-[250px]" data-node-id="422:852" style={{ fontVariationSettings: '"wdth" 100' }}>
          Thẻ 1
        </p>
        <div className="absolute left-[315px] size-[20px] top-[9px]" data-node-id="422:853" data-name="Icon / close">
          <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconClose} />
        </div>
        <p className="[word-break:break-word] absolute font-['Roboto:Medium'] font-medium h-[14px] leading-[normal] left-[15px] text-[#5e6b85] text-[12px] top-[33px] w-[82px]" data-node-id="422:855" style={{ fontVariationSettings: '"wdth" 100' }}>
          Mặt trước
        </p>
        <div className="absolute bg-white border border-[#e5ebf5] border-solid h-[32px] left-[15px] overflow-clip rounded-[8px] top-[48px] w-[258px]" data-node-id="422:856" data-name="Input / mặt trước">
          <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal h-[16px] leading-[normal] left-[9px] text-[#5e6b85] text-[12px] top-[7px] w-[238px]" data-node-id="422:857" style={{ fontVariationSettings: '"wdth" 100' }}>
            Nhập câu hỏi hoặc thuật ngữ
          </p>
        </div>
        <div className="absolute bg-[#f0edff] border border-[#f0edff] border-solid h-[32px] left-[281px] overflow-clip rounded-[8px] top-[48px] w-[47px]" data-node-id="422:858" data-name="Action / ảnh mặt trước">
          <div className="absolute left-[11px] size-[24px] top-[3px]" data-node-id="422:859" data-name="Icon / image">
            <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconImage} />
          </div>
        </div>
        <p className="[word-break:break-word] absolute font-['Roboto:Medium'] font-medium h-[14px] leading-[normal] left-[15px] text-[#5e6b85] text-[12px] top-[82px] w-[82px]" data-node-id="422:863" style={{ fontVariationSettings: '"wdth" 100' }}>
          Mặt sau
        </p>
        <div className="absolute bg-white border border-[#e5ebf5] border-solid h-[32px] left-[15px] overflow-clip rounded-[8px] top-[97px] w-[258px]" data-node-id="422:864" data-name="Input / mặt sau">
          <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal h-[16px] leading-[normal] left-[9px] text-[#5e6b85] text-[12px] top-[7px] w-[238px]" data-node-id="422:865" style={{ fontVariationSettings: '"wdth" 100' }}>
            Nhập đáp án hoặc giải thích
          </p>
        </div>
        <div className="absolute bg-[#f0edff] border border-[#f0edff] border-solid h-[32px] left-[281px] overflow-clip rounded-[8px] top-[97px] w-[47px]" data-node-id="422:866" data-name="Action / ảnh mặt sau">
          <div className="absolute left-[11px] size-[24px] top-[3px]" data-node-id="422:867" data-name="Icon / image">
            <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconImage} />
          </div>
        </div>
        <div className="absolute left-[332px] size-[6px] top-[60px]" data-node-id="422:871">
          <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgEllipse2} />
        </div>
        <div className="absolute left-[332px] size-[6px] top-[110px]" data-node-id="422:872">
          <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgEllipse2} />
        </div>
      </div>
      <div className="absolute bg-white border border-[#e5ebf5] border-solid h-[140px] left-[24px] overflow-clip rounded-[16px] top-[492px] w-[345px]" data-node-id="422:873" data-name="Card / Flashcard 2">
        <p className="[word-break:break-word] absolute font-['Roboto:Bold'] font-bold h-[18px] leading-[normal] left-[15px] text-[#1a243d] text-[14px] top-[9px] w-[250px]" data-node-id="422:874" style={{ fontVariationSettings: '"wdth" 100' }}>
          Thẻ 2
        </p>
        <div className="absolute left-[315px] size-[20px] top-[9px]" data-node-id="422:875" data-name="Icon / close">
          <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconClose} />
        </div>
        <p className="[word-break:break-word] absolute font-['Roboto:Medium'] font-medium h-[14px] leading-[normal] left-[15px] text-[#5e6b85] text-[12px] top-[33px] w-[82px]" data-node-id="422:877" style={{ fontVariationSettings: '"wdth" 100' }}>
          Mặt trước
        </p>
        <div className="absolute bg-white border border-[#e5ebf5] border-solid h-[32px] left-[15px] overflow-clip rounded-[8px] top-[48px] w-[258px]" data-node-id="422:878" data-name="Input / mặt trước">
          <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal h-[16px] leading-[normal] left-[9px] text-[#5e6b85] text-[12px] top-[7px] w-[238px]" data-node-id="422:879" style={{ fontVariationSettings: '"wdth" 100' }}>
            Nhập câu hỏi hoặc thuật ngữ
          </p>
        </div>
        <div className="absolute bg-[#f0edff] border border-[#f0edff] border-solid h-[32px] left-[281px] overflow-clip rounded-[8px] top-[48px] w-[47px]" data-node-id="422:880" data-name="Action / ảnh mặt trước">
          <div className="absolute left-[11px] size-[24px] top-[3px]" data-node-id="422:881" data-name="Icon / image">
            <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconImage} />
          </div>
        </div>
        <p className="[word-break:break-word] absolute font-['Roboto:Medium'] font-medium h-[14px] leading-[normal] left-[15px] text-[#5e6b85] text-[12px] top-[82px] w-[82px]" data-node-id="422:885" style={{ fontVariationSettings: '"wdth" 100' }}>
          Mặt sau
        </p>
        <div className="absolute bg-white border border-[#e5ebf5] border-solid h-[32px] left-[15px] overflow-clip rounded-[8px] top-[97px] w-[258px]" data-node-id="422:886" data-name="Input / mặt sau">
          <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal h-[16px] leading-[normal] left-[9px] text-[#5e6b85] text-[12px] top-[7px] w-[238px]" data-node-id="422:887" style={{ fontVariationSettings: '"wdth" 100' }}>
            Nhập đáp án hoặc giải thích
          </p>
        </div>
        <div className="absolute bg-[#f0edff] border border-[#f0edff] border-solid h-[32px] left-[281px] overflow-clip rounded-[8px] top-[97px] w-[47px]" data-node-id="422:888" data-name="Action / ảnh mặt sau">
          <div className="absolute left-[11px] size-[24px] top-[3px]" data-node-id="422:889" data-name="Icon / image">
            <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconImage} />
          </div>
        </div>
        <div className="absolute left-[332px] size-[6px] top-[61px]" data-node-id="422:893">
          <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgEllipse2} />
        </div>
        <div className="absolute left-[332px] size-[6px] top-[110px]" data-node-id="422:894">
          <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgEllipse2} />
        </div>
      </div>
      <a className="absolute bg-[#edebff] block cursor-pointer h-[48px] left-[24px] rounded-[14px] top-[683px] w-[165px]" data-node-id="422:895" data-name="CTA / Import" />
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[106.5px] text-[#6158ef] text-[14px] text-center top-[697.5px] w-[149px]" data-node-id="422:896" style={{ fontVariationSettings: '"wdth" 100' }}>
        Import
      </p>
      <a className="absolute bg-[#6158ef] block cursor-pointer h-[48px] left-[24px] overflow-clip rounded-[14px] top-[747px] w-[345px]" data-node-id="422:897" data-name="CTA / Lưu bộ thẻ">
        <div className="absolute bg-[rgba(255,255,255,0)] h-[48px] left-0 top-0 w-[345px]" data-node-id="422:898" data-name="PROTOTYPE / Import flashcard" />
      </a>
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[196.5px] text-[14px] text-center text-white top-[761.5px] w-[329px]" data-node-id="422:899" style={{ fontVariationSettings: '"wdth" 100' }}>
        Lưu bộ thẻ
      </p>
      <a className="absolute bg-[rgba(255,255,255,0)] block cursor-pointer left-[13px] size-[48px] top-[44.5px]" data-node-id="422:900" data-name="PROTOTYPE / Back về module" />
      <a className="absolute block cursor-pointer left-[13px] size-[48px] top-[44.5px]" data-node-id="422:901" data-name="PROTOTYPE / Back về module">
        <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgPrototypeBackVModule} />
      </a>
      <button className="absolute block cursor-pointer left-[13px] size-[48px] top-[44.5px]" data-node-id="422:902" data-name="PROTOTYPE / Back về module">
        <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgPrototypeBackVModule1} />
      </button>
      <div className="absolute bg-[#f0edff] border border-[#e5ebf5] border-solid h-[48px] left-[204px] overflow-clip rounded-[14px] top-[683px] w-[165px]" data-node-id="422:903" data-name="CTA / Thêm flashcard">
        <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Bold'] font-bold h-[16px] leading-[normal] left-[81.5px] text-[#635cf0] text-[14px] text-center top-[13px] w-[149px]" data-node-id="422:904" style={{ fontVariationSettings: '"wdth" 100' }}>
          Thêm flashcard
        </p>
      </div>
      <div className="absolute h-0 left-[24px] top-[325px] w-[345px]" data-node-id="422:905" data-name="Divider / Mô tả - Thẻ">
        <div className="absolute inset-[-1px_0_0_0]">
          <img alt="" className="block max-w-none size-full" src={imgDividerMoTTh} />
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
