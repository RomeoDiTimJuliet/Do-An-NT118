const assetPathPrefix = "https://www.figma.com/api/mcp/asset/2c7a8a8e-586b-403e-b6b5-096da0e74f40";
const imgCheckedTrue = `${assetPathPrefix}/73803.svg`;
const imgPlus = `${assetPathPrefix}/50566.svg`;
const imgBack = `${assetPathPrefix}/f8f57.svg`;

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

export default function Screen409ANhpCauHiThCong() {
  return (
    <div className="bg-[#f6f8fc] overflow-clip relative rounded-[28px] size-full" data-node-id="422:95" data-name="SCREEN 4 | 09a • Nhập câu hỏi thủ công">
      <div className="absolute content-stretch flex flex-col h-[68px] items-start left-[24px] overflow-clip pt-[20px] top-[764px] w-[345px]" data-node-id="422:96" data-name="Question actions">
        <div className="content-stretch cursor-pointer flex gap-[12px] items-center justify-end relative shrink-0 w-full" data-node-id="422:97" data-name="Floating actions">
          <a className="bg-[#edebff] border border-[#635bff] border-solid content-stretch flex flex-col items-center justify-center relative rounded-[24px] shrink-0 size-[48px]" data-node-id="422:98" data-name="Add question button">
            <div className="relative shrink-0 size-[20px]" data-node-id="422:99" data-name="plus">
              <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgPlus} />
            </div>
          </a>
          <a className="bg-[#635bff] content-stretch flex h-[48px] items-center justify-center px-[16px] relative rounded-[14px] shrink-0" data-node-id="422:101" data-name="Save question button">
            <p className="[word-break:break-word] font-['Roboto:Bold'] font-bold leading-[normal] relative shrink-0 text-[14px] text-left text-white whitespace-nowrap" data-node-id="422:102" style={{ fontVariationSettings: '"wdth" 100' }}>
              Save
            </p>
          </a>
        </div>
      </div>
      <p className="[word-break:break-word] absolute font-['Roboto:Medium'] font-medium leading-[normal] left-[24px] text-[#635bff] text-[12px] top-[651px] w-[345px]" data-node-id="422:103" style={{ fontVariationSettings: '"wdth" 100' }}>
        Đáp án đúng: B · Chỉ chọn một đáp án
      </p>
      <div className="absolute content-stretch flex flex-col gap-[12px] items-start left-[24px] overflow-clip top-[384px] w-[345px]" data-node-id="422:104" data-name="Answer inputs">
        <div className="bg-white border border-[#d6deeb] border-solid content-stretch flex gap-[12px] h-[54px] items-center overflow-clip p-[14px] relative rounded-[14px] shrink-0 w-full" data-node-id="422:105" data-name="Answer input">
          <div className="bg-[#f6f8fc] content-stretch flex items-center justify-center overflow-clip relative rounded-[8px] shrink-0 size-[26px]" data-node-id="422:106" data-name="Answer letter">
            <p className="[word-break:break-word] font-['Roboto:Bold'] font-bold leading-[normal] relative shrink-0 text-[13px] text-[color:var(--color\/text\/muted,#5f6b84)] whitespace-nowrap" data-node-id="422:107" style={{ fontVariationSettings: '"wdth" 100' }}>
              A
            </p>
          </div>
          <p className="[word-break:break-word] flex-[1_0_0] font-['Roboto:Regular'] font-normal leading-[normal] min-w-px relative text-[14px] text-[color:var(--color\/text\/primary,#18233c)]" data-node-id="422:108" style={{ fontVariationSettings: '"wdth" 100' }}>
            Lưu trữ dữ liệu
          </p>
          <ComponentCheckbox className="bg-white block border-[#cbd5e1] border-[1.5px] border-solid cursor-pointer relative rounded-[4px] shrink-0 size-[18px]" />
        </div>
        <div className="bg-[#edebff] border border-[#635bff] border-solid content-stretch flex gap-[12px] h-[54px] items-center overflow-clip p-[14px] relative rounded-[14px] shrink-0 w-full" data-node-id="422:110" data-name="Answer input">
          <div className="bg-[#635bff] content-stretch flex items-center justify-center overflow-clip relative rounded-[8px] shrink-0 size-[26px]" data-node-id="422:111" data-name="Answer letter">
            <p className="[word-break:break-word] font-['Roboto:Bold'] font-bold leading-[normal] relative shrink-0 text-[13px] text-white whitespace-nowrap" data-node-id="422:112" style={{ fontVariationSettings: '"wdth" 100' }}>
              B
            </p>
          </div>
          <p className="[word-break:break-word] flex-[1_0_0] font-['Roboto:Regular'] font-normal leading-[normal] min-w-px relative text-[14px] text-[color:var(--color\/text\/primary,#18233c)]" data-node-id="422:113" style={{ fontVariationSettings: '"wdth" 100' }}>
            Định tuyến gói tin
          </p>
          <ComponentCheckbox checked className="block cursor-pointer relative shrink-0 size-[18px]" />
        </div>
        <div className="bg-white border border-[#d6deeb] border-solid content-stretch flex gap-[12px] h-[54px] items-center overflow-clip p-[14px] relative rounded-[14px] shrink-0 w-full" data-node-id="422:115" data-name="Answer input">
          <div className="bg-[#f6f8fc] content-stretch flex items-center justify-center overflow-clip relative rounded-[8px] shrink-0 size-[26px]" data-node-id="422:116" data-name="Answer letter">
            <p className="[word-break:break-word] font-['Roboto:Bold'] font-bold leading-[normal] relative shrink-0 text-[13px] text-[color:var(--color\/text\/muted,#5f6b84)] whitespace-nowrap" data-node-id="422:117" style={{ fontVariationSettings: '"wdth" 100' }}>
              C
            </p>
          </div>
          <p className="[word-break:break-word] flex-[1_0_0] font-['Roboto:Regular'] font-normal leading-[normal] min-w-px relative text-[14px] text-[color:var(--color\/text\/primary,#18233c)]" data-node-id="422:118" style={{ fontVariationSettings: '"wdth" 100' }}>
            Khuếch đại tín hiệu
          </p>
          <ComponentCheckbox className="bg-white block border-[#cbd5e1] border-[1.5px] border-solid cursor-pointer relative rounded-[4px] shrink-0 size-[18px]" />
        </div>
        <div className="bg-white border border-[#d6deeb] border-solid content-stretch flex gap-[12px] h-[54px] items-center overflow-clip p-[14px] relative rounded-[14px] shrink-0 w-full" data-node-id="422:120" data-name="Answer input">
          <div className="bg-[#f6f8fc] content-stretch flex items-center justify-center overflow-clip relative rounded-[8px] shrink-0 size-[26px]" data-node-id="422:121" data-name="Answer letter">
            <p className="[word-break:break-word] font-['Roboto:Bold'] font-bold leading-[normal] relative shrink-0 text-[13px] text-[color:var(--color\/text\/muted,#5f6b84)] whitespace-nowrap" data-node-id="422:122" style={{ fontVariationSettings: '"wdth" 100' }}>
              D
            </p>
          </div>
          <p className="[word-break:break-word] flex-[1_0_0] font-['Roboto:Regular'] font-normal leading-[normal] min-w-px relative text-[14px] text-[color:var(--color\/text\/primary,#18233c)]" data-node-id="422:123" style={{ fontVariationSettings: '"wdth" 100' }}>
            Cấp nguồn cho thiết bị
          </p>
          <ComponentCheckbox className="bg-white block border-[#cbd5e1] border-[1.5px] border-solid cursor-pointer relative rounded-[4px] shrink-0 size-[18px]" />
        </div>
      </div>
      <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[24px] text-[12px] text-[color:var(--color\/text\/muted,#5f6b84)] top-[354px] w-[345px]" data-node-id="422:125" style={{ fontVariationSettings: '"wdth" 100' }}>
        Chọn ô bên phải để đánh dấu đáp án đúng.
      </p>
      <p className="[word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[24px] text-[18px] text-[color:var(--color\/text\/primary,#18233c)] top-[324px] w-[345px]" data-node-id="422:126" style={{ fontVariationSettings: '"wdth" 100' }}>
        Các câu trả lời
      </p>
      <div className="absolute content-stretch flex flex-col gap-[8px] items-start left-[24px] overflow-clip top-[180px] w-[345px]" data-node-id="422:127" data-name="Question content">
        <p className="[word-break:break-word] font-['Roboto:Medium'] font-medium leading-[normal] relative shrink-0 text-[12px] text-[color:var(--color\/text\/muted,#5f6b84)] w-full" data-node-id="422:128" style={{ fontVariationSettings: '"wdth" 100' }}>
          Tiêu đề / nội dung câu hỏi *
        </p>
        <div className="bg-white border border-[#d6deeb] border-solid content-stretch flex flex-col h-[96px] items-start overflow-clip p-[14px] relative rounded-[14px] shrink-0 w-full" data-node-id="422:129" data-name="Question input">
          <p className="[word-break:break-word] font-['Roboto:Regular'] font-normal leading-[21px] relative shrink-0 text-[14px] text-[color:var(--color\/text\/primary,#18233c)] w-full" data-node-id="422:130" style={{ fontVariationSettings: '"wdth" 100' }}>
            Chức năng chính của bộ định tuyến (router) trong mạng máy tính là gì?
          </p>
        </div>
      </div>
      <div className="absolute content-stretch flex h-[30px] items-center justify-between left-[24px] overflow-clip top-[132px] w-[345px]" data-node-id="422:131" data-name="Question metadata">
        <p className="[word-break:break-word] font-['Roboto:Bold'] font-bold leading-[normal] relative shrink-0 text-[18px] text-[color:var(--color\/text\/primary,#18233c)] whitespace-nowrap" data-node-id="422:132" style={{ fontVariationSettings: '"wdth" 100' }}>
          Câu hỏi 01
        </p>
        <div className="bg-[#edebff] content-stretch flex items-start overflow-clip px-[10px] py-[6px] relative rounded-[8px] shrink-0" data-node-id="422:133" data-name="Question type">
          <p className="[word-break:break-word] font-['Roboto:Medium'] font-medium leading-[normal] relative shrink-0 text-[#635bff] text-[12px] whitespace-nowrap" data-node-id="422:134" style={{ fontVariationSettings: '"wdth" 100' }}>
            Trắc nghiệm · 1 đáp án
          </p>
        </div>
      </div>
      <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[24px] text-[12px] text-[color:var(--color\/text\/muted,#5f6b84)] top-[94px] w-[345px]" data-node-id="422:135" style={{ fontVariationSettings: '"wdth" 100' }}>
        Bước 1/2 · Thêm câu hỏi vào bộ kiểm tra
      </p>
      <p className="[word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[60px] text-[22px] text-[color:var(--color\/text\/primary,#18233c)] top-[53px] w-[309px]" data-node-id="422:136" style={{ fontVariationSettings: '"wdth" 100' }}>
        Soạn câu hỏi thủ công
      </p>
      <div className="absolute left-[24px] size-[24px] top-[54px]" data-node-id="422:137" data-name="Back">
        <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgBack} />
      </div>
      <p className="[word-break:break-word] absolute font-['Roboto:Bold'] font-bold h-[20px] leading-[normal] left-[24px] text-[12px] text-[color:var(--color\/text\/primary,#18233c)] top-[10px] w-[60px]" data-node-id="422:139" style={{ fontVariationSettings: '"wdth" 100' }}>
        9:41
      </p>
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
