const assetPathPrefix = "https://www.figma.com/api/mcp/asset/38d9b83d-b431-477d-8826-a20c0b8c58d8";
const imgCheckedTrue = `${assetPathPrefix}/73803.svg`;
const imgBack = `${assetPathPrefix}/f8f57.svg`;
const imgPlus = `${assetPathPrefix}/5cd4b.svg`;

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

export default function Screen409BNhpThCongHaiCauHi() {
  return (
    <div className="bg-[#f6f8fc] overflow-clip relative rounded-[28px] size-full" data-node-id="422:7" data-name="SCREEN 4 | 09b • Nhập thủ công hai câu hỏi">
      <div className="absolute h-[132px] left-0 overflow-clip top-0 w-[393px]" data-node-id="422:8" data-name="Screen header">
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[24px] text-[12px] text-[color:var(--color\/text\/muted,#5f6b84)] top-[94px] w-[345px]" data-node-id="422:9" style={{ fontVariationSettings: '"wdth" 100' }}>
          Bước 1/2 · Thêm câu hỏi vào bộ kiểm tra
        </p>
        <p className="[word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[60px] text-[22px] text-[color:var(--color\/text\/primary,#18233c)] top-[53px] w-[309px]" data-node-id="422:10" style={{ fontVariationSettings: '"wdth" 100' }}>
          Soạn câu hỏi thủ công
        </p>
        <button className="absolute block cursor-pointer left-[24px] size-[24px] top-[54px]" data-node-id="422:11" data-name="Back">
          <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgBack} />
        </button>
        <p className="[word-break:break-word] absolute font-['Roboto:Bold'] font-bold h-[20px] leading-[normal] left-[24px] text-[12px] text-[color:var(--color\/text\/primary,#18233c)] top-[10px] w-[60px]" data-node-id="422:13" style={{ fontVariationSettings: '"wdth" 100' }}>
          9:41
        </p>
      </div>
      <div className="absolute content-stretch flex flex-col h-[68px] items-start left-[24px] overflow-clip pt-[20px] top-[764px] w-[345px]" data-node-id="422:14" data-name="Question actions">
        <div className="content-stretch flex gap-[12px] items-center justify-end relative shrink-0 w-full" data-node-id="422:15" data-name="Floating actions">
          <div className="bg-[#edebff] border border-[#635bff] border-solid content-stretch flex flex-col items-center justify-center relative rounded-[24px] shrink-0 size-[48px]" data-node-id="422:16" data-name="Add question button">
            <div className="relative shrink-0 size-[20px]" data-node-id="422:17" data-name="plus">
              <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgPlus} />
            </div>
          </div>
          <a className="bg-[#635bff] content-stretch cursor-pointer flex h-[48px] items-center justify-center px-[16px] relative rounded-[14px] shrink-0" data-node-id="422:19" data-name="Save question button">
            <p className="[word-break:break-word] font-['Roboto:Bold'] font-bold leading-[normal] relative shrink-0 text-[14px] text-left text-white whitespace-nowrap" data-node-id="422:20" style={{ fontVariationSettings: '"wdth" 100' }}>
              Save
            </p>
          </a>
        </div>
      </div>
      <div className="absolute h-[632px] left-0 overflow-x-clip overflow-y-auto top-[132px] w-[393px]" data-node-id="422:21" data-name="Question scroll viewport">
        <div className="absolute content-stretch flex flex-col h-[1255px] items-start left-0 overflow-clip px-[24px] top-0 w-[393px]" data-node-id="422:22" data-name="Question form">
          <div className="content-stretch flex flex-col items-start overflow-clip relative shrink-0 w-full" data-node-id="422:23" data-name="Question section">
            <div className="content-stretch flex h-[30px] items-center justify-between overflow-clip relative shrink-0 w-full" data-node-id="422:24" data-name="Question metadata">
              <p className="[word-break:break-word] font-['Roboto:Bold'] font-bold leading-[normal] relative shrink-0 text-[18px] text-[color:var(--color\/text\/primary,#18233c)] whitespace-nowrap" data-node-id="422:25" style={{ fontVariationSettings: '"wdth" 100' }}>
                Câu hỏi 01
              </p>
              <div className="bg-[#edebff] content-stretch flex items-start overflow-clip px-[10px] py-[6px] relative rounded-[8px] shrink-0" data-node-id="422:26" data-name="Question type">
                <p className="[word-break:break-word] font-['Roboto:Medium'] font-medium leading-[normal] relative shrink-0 text-[#635bff] text-[12px] whitespace-nowrap" data-node-id="422:27" style={{ fontVariationSettings: '"wdth" 100' }}>
                  Trắc nghiệm · 1 đáp án
                </p>
              </div>
            </div>
            <div className="content-stretch flex flex-col gap-[8px] items-start overflow-clip pt-[18px] relative shrink-0 w-full" data-node-id="422:28" data-name="Question content">
              <p className="[word-break:break-word] font-['Roboto:Medium'] font-medium leading-[14px] relative shrink-0 text-[12px] text-[color:var(--color\/text\/muted,#5f6b84)] w-full" data-node-id="422:29" style={{ fontVariationSettings: '"wdth" 100' }}>
                Tiêu đề / nội dung câu hỏi *
              </p>
              <div className="bg-white border border-[#d6deeb] border-solid content-stretch flex flex-col h-[96px] items-start overflow-clip p-[14px] relative rounded-[14px] shrink-0 w-full" data-node-id="422:30" data-name="Question input">
                <p className="[word-break:break-word] font-['Roboto:Regular'] font-normal leading-[21px] relative shrink-0 text-[14px] text-[color:var(--color\/text\/primary,#18233c)] w-full" data-node-id="422:31" style={{ fontVariationSettings: '"wdth" 100' }}>
                  Chức năng chính của bộ định tuyến (router) trong mạng máy tính là gì?
                </p>
              </div>
            </div>
            <div className="[word-break:break-word] content-stretch flex flex-col gap-[8px] items-start overflow-clip pt-[26px] relative shrink-0 w-full" data-node-id="422:32" data-name="Answer guidance">
              <p className="font-['Roboto:Bold'] font-bold leading-[22px] relative shrink-0 text-[18px] text-[color:var(--color\/text\/primary,#18233c)] w-full" data-node-id="422:33" style={{ fontVariationSettings: '"wdth" 100' }}>
                Các câu trả lời
              </p>
              <p className="font-['Roboto:Regular'] font-normal leading-[14px] relative shrink-0 text-[12px] text-[color:var(--color\/text\/muted,#5f6b84)] w-full" data-node-id="422:34" style={{ fontVariationSettings: '"wdth" 100' }}>
                Chọn ô bên phải để đánh dấu đáp án đúng.
              </p>
            </div>
            <div className="content-stretch flex flex-col gap-[12px] items-start overflow-clip pt-[16px] relative shrink-0 w-full" data-node-id="422:35" data-name="Answer inputs">
              <div className="bg-white border border-[#d6deeb] border-solid content-stretch flex gap-[12px] h-[54px] items-center overflow-clip p-[14px] relative rounded-[14px] shrink-0 w-full" data-node-id="422:36" data-name="Answer input">
                <div className="bg-[#f6f8fc] content-stretch flex items-center justify-center overflow-clip relative rounded-[8px] shrink-0 size-[26px]" data-node-id="422:37" data-name="Answer letter">
                  <p className="[word-break:break-word] font-['Roboto:Bold'] font-bold leading-[normal] relative shrink-0 text-[13px] text-[color:var(--color\/text\/muted,#5f6b84)] whitespace-nowrap" data-node-id="422:38" style={{ fontVariationSettings: '"wdth" 100' }}>
                    A
                  </p>
                </div>
                <p className="[word-break:break-word] flex-[1_0_0] font-['Roboto:Regular'] font-normal leading-[normal] min-w-px relative text-[14px] text-[color:var(--color\/text\/primary,#18233c)]" data-node-id="422:39" style={{ fontVariationSettings: '"wdth" 100' }}>
                  Lưu trữ dữ liệu
                </p>
                <ComponentCheckbox className="bg-white block border-[#cbd5e1] border-[1.5px] border-solid cursor-pointer relative rounded-[4px] shrink-0 size-[18px]" />
              </div>
              <div className="bg-[#edebff] border border-[#635bff] border-solid content-stretch flex gap-[12px] h-[54px] items-center overflow-clip p-[14px] relative rounded-[14px] shrink-0 w-full" data-node-id="422:41" data-name="Answer input">
                <div className="bg-[#635bff] content-stretch flex items-center justify-center overflow-clip relative rounded-[8px] shrink-0 size-[26px]" data-node-id="422:42" data-name="Answer letter">
                  <p className="[word-break:break-word] font-['Roboto:Bold'] font-bold leading-[normal] relative shrink-0 text-[13px] text-white whitespace-nowrap" data-node-id="422:43" style={{ fontVariationSettings: '"wdth" 100' }}>
                    B
                  </p>
                </div>
                <p className="[word-break:break-word] flex-[1_0_0] font-['Roboto:Regular'] font-normal leading-[normal] min-w-px relative text-[14px] text-[color:var(--color\/text\/primary,#18233c)]" data-node-id="422:44" style={{ fontVariationSettings: '"wdth" 100' }}>
                  Định tuyến gói tin
                </p>
                <ComponentCheckbox checked className="block cursor-pointer relative shrink-0 size-[18px]" />
              </div>
              <div className="bg-white border border-[#d6deeb] border-solid content-stretch flex gap-[12px] h-[54px] items-center overflow-clip p-[14px] relative rounded-[14px] shrink-0 w-full" data-node-id="422:46" data-name="Answer input">
                <div className="bg-[#f6f8fc] content-stretch flex items-center justify-center overflow-clip relative rounded-[8px] shrink-0 size-[26px]" data-node-id="422:47" data-name="Answer letter">
                  <p className="[word-break:break-word] font-['Roboto:Bold'] font-bold leading-[normal] relative shrink-0 text-[13px] text-[color:var(--color\/text\/muted,#5f6b84)] whitespace-nowrap" data-node-id="422:48" style={{ fontVariationSettings: '"wdth" 100' }}>
                    C
                  </p>
                </div>
                <p className="[word-break:break-word] flex-[1_0_0] font-['Roboto:Regular'] font-normal leading-[normal] min-w-px relative text-[14px] text-[color:var(--color\/text\/primary,#18233c)]" data-node-id="422:49" style={{ fontVariationSettings: '"wdth" 100' }}>
                  Khuếch đại tín hiệu
                </p>
                <ComponentCheckbox className="bg-white block border-[#cbd5e1] border-[1.5px] border-solid cursor-pointer relative rounded-[4px] shrink-0 size-[18px]" />
              </div>
              <div className="bg-white border border-[#d6deeb] border-solid content-stretch flex gap-[12px] h-[54px] items-center overflow-clip p-[14px] relative rounded-[14px] shrink-0 w-full" data-node-id="422:51" data-name="Answer input">
                <div className="bg-[#f6f8fc] content-stretch flex items-center justify-center overflow-clip relative rounded-[8px] shrink-0 size-[26px]" data-node-id="422:52" data-name="Answer letter">
                  <p className="[word-break:break-word] font-['Roboto:Bold'] font-bold leading-[normal] relative shrink-0 text-[13px] text-[color:var(--color\/text\/muted,#5f6b84)] whitespace-nowrap" data-node-id="422:53" style={{ fontVariationSettings: '"wdth" 100' }}>
                    D
                  </p>
                </div>
                <p className="[word-break:break-word] flex-[1_0_0] font-['Roboto:Regular'] font-normal leading-[normal] min-w-px relative text-[14px] text-[color:var(--color\/text\/primary,#18233c)]" data-node-id="422:54" style={{ fontVariationSettings: '"wdth" 100' }}>
                  Cấp nguồn cho thiết bị
                </p>
                <ComponentCheckbox className="bg-white block border-[#cbd5e1] border-[1.5px] border-solid cursor-pointer relative rounded-[4px] shrink-0 size-[18px]" />
              </div>
            </div>
            <div className="content-stretch flex flex-col items-start overflow-clip pt-[15px] relative shrink-0 w-full" data-node-id="422:56" data-name="Selection summary">
              <p className="[word-break:break-word] font-['Roboto:Medium'] font-medium leading-[14px] relative shrink-0 text-[#635bff] text-[12px] w-full" data-node-id="422:57" style={{ fontVariationSettings: '"wdth" 100' }}>
                Đáp án đúng: B · Chỉ chọn một đáp án
              </p>
            </div>
          </div>
          <div className="content-stretch flex flex-col items-start overflow-clip py-[26px] relative shrink-0 w-full" data-node-id="422:58" data-name="Question separator">
            <div className="bg-[#d6deeb] h-px relative shrink-0 w-full" data-node-id="422:59" data-name="Divider" />
          </div>
          <div className="content-stretch flex flex-col items-start overflow-clip relative shrink-0 w-full" data-node-id="422:60" data-name="Question section">
            <div className="content-stretch flex h-[30px] items-center justify-between overflow-clip relative shrink-0 w-full" data-node-id="422:61" data-name="Question metadata">
              <p className="[word-break:break-word] font-['Roboto:Bold'] font-bold leading-[normal] relative shrink-0 text-[18px] text-[color:var(--color\/text\/primary,#18233c)] whitespace-nowrap" data-node-id="422:62" style={{ fontVariationSettings: '"wdth" 100' }}>
                Câu hỏi 02
              </p>
              <div className="bg-[#edebff] content-stretch flex items-start overflow-clip px-[10px] py-[6px] relative rounded-[8px] shrink-0" data-node-id="422:63" data-name="Question type">
                <p className="[word-break:break-word] font-['Roboto:Medium'] font-medium leading-[normal] relative shrink-0 text-[#635bff] text-[12px] whitespace-nowrap" data-node-id="422:64" style={{ fontVariationSettings: '"wdth" 100' }}>
                  Trắc nghiệm · 1 đáp án
                </p>
              </div>
            </div>
            <div className="content-stretch flex flex-col gap-[8px] items-start overflow-clip pt-[18px] relative shrink-0 w-full" data-node-id="422:65" data-name="Question content">
              <p className="[word-break:break-word] font-['Roboto:Medium'] font-medium leading-[14px] relative shrink-0 text-[12px] text-[color:var(--color\/text\/muted,#5f6b84)] w-full" data-node-id="422:66" style={{ fontVariationSettings: '"wdth" 100' }}>
                Tiêu đề / nội dung câu hỏi *
              </p>
              <div className="bg-white border border-[#d6deeb] border-solid content-stretch flex flex-col h-[96px] items-start overflow-clip p-[14px] relative rounded-[14px] shrink-0 w-full" data-node-id="422:67" data-name="Question input">
                <p className="[word-break:break-word] font-['Roboto:Regular'] font-normal leading-[21px] relative shrink-0 text-[14px] text-[color:var(--color\/text\/muted,#5f6b84)] w-full" data-node-id="422:68" style={{ fontVariationSettings: '"wdth" 100' }}>
                  Nhập nội dung câu hỏi...
                </p>
              </div>
            </div>
            <div className="[word-break:break-word] content-stretch flex flex-col gap-[8px] items-start overflow-clip pt-[26px] relative shrink-0 w-full" data-node-id="422:69" data-name="Answer guidance">
              <p className="font-['Roboto:Bold'] font-bold leading-[22px] relative shrink-0 text-[18px] text-[color:var(--color\/text\/primary,#18233c)] w-full" data-node-id="422:70" style={{ fontVariationSettings: '"wdth" 100' }}>
                Các câu trả lời
              </p>
              <p className="font-['Roboto:Regular'] font-normal leading-[14px] relative shrink-0 text-[12px] text-[color:var(--color\/text\/muted,#5f6b84)] w-full" data-node-id="422:71" style={{ fontVariationSettings: '"wdth" 100' }}>
                Chọn ô bên phải để đánh dấu đáp án đúng.
              </p>
            </div>
            <div className="content-stretch flex flex-col gap-[12px] items-start overflow-clip pt-[16px] relative shrink-0 w-full" data-node-id="422:72" data-name="Answer inputs">
              <div className="bg-white border border-[#d6deeb] border-solid content-stretch flex gap-[12px] h-[54px] items-center overflow-clip p-[14px] relative rounded-[14px] shrink-0 w-full" data-node-id="422:73" data-name="Answer input">
                <div className="bg-[#f6f8fc] content-stretch flex items-center justify-center overflow-clip relative rounded-[8px] shrink-0 size-[26px]" data-node-id="422:74" data-name="Answer letter">
                  <p className="[word-break:break-word] font-['Roboto:Bold'] font-bold leading-[normal] relative shrink-0 text-[13px] text-[color:var(--color\/text\/muted,#5f6b84)] whitespace-nowrap" data-node-id="422:75" style={{ fontVariationSettings: '"wdth" 100' }}>
                    A
                  </p>
                </div>
                <p className="[word-break:break-word] flex-[1_0_0] font-['Roboto:Regular'] font-normal leading-[normal] min-w-px relative text-[14px] text-[color:var(--color\/text\/muted,#5f6b84)]" data-node-id="422:76" style={{ fontVariationSettings: '"wdth" 100' }}>
                  Nhập đáp án A...
                </p>
                <ComponentCheckbox className="bg-white block border-[#cbd5e1] border-[1.5px] border-solid cursor-pointer relative rounded-[4px] shrink-0 size-[18px]" />
              </div>
              <div className="bg-white border border-[#d6deeb] border-solid content-stretch flex gap-[12px] h-[54px] items-center overflow-clip p-[14px] relative rounded-[14px] shrink-0 w-full" data-node-id="422:78" data-name="Answer input">
                <div className="bg-[#f6f8fc] content-stretch flex items-center justify-center overflow-clip relative rounded-[8px] shrink-0 size-[26px]" data-node-id="422:79" data-name="Answer letter">
                  <p className="[word-break:break-word] font-['Roboto:Bold'] font-bold leading-[normal] relative shrink-0 text-[13px] text-[color:var(--color\/text\/muted,#5f6b84)] whitespace-nowrap" data-node-id="422:80" style={{ fontVariationSettings: '"wdth" 100' }}>
                    B
                  </p>
                </div>
                <p className="[word-break:break-word] flex-[1_0_0] font-['Roboto:Regular'] font-normal leading-[normal] min-w-px relative text-[14px] text-[color:var(--color\/text\/muted,#5f6b84)]" data-node-id="422:81" style={{ fontVariationSettings: '"wdth" 100' }}>
                  Nhập đáp án B...
                </p>
                <ComponentCheckbox className="bg-white block border-[#cbd5e1] border-[1.5px] border-solid cursor-pointer relative rounded-[4px] shrink-0 size-[18px]" />
              </div>
              <div className="bg-white border border-[#d6deeb] border-solid content-stretch flex gap-[12px] h-[54px] items-center overflow-clip p-[14px] relative rounded-[14px] shrink-0 w-full" data-node-id="422:83" data-name="Answer input">
                <div className="bg-[#f6f8fc] content-stretch flex items-center justify-center overflow-clip relative rounded-[8px] shrink-0 size-[26px]" data-node-id="422:84" data-name="Answer letter">
                  <p className="[word-break:break-word] font-['Roboto:Bold'] font-bold leading-[normal] relative shrink-0 text-[13px] text-[color:var(--color\/text\/muted,#5f6b84)] whitespace-nowrap" data-node-id="422:85" style={{ fontVariationSettings: '"wdth" 100' }}>
                    C
                  </p>
                </div>
                <p className="[word-break:break-word] flex-[1_0_0] font-['Roboto:Regular'] font-normal leading-[normal] min-w-px relative text-[14px] text-[color:var(--color\/text\/muted,#5f6b84)]" data-node-id="422:86" style={{ fontVariationSettings: '"wdth" 100' }}>
                  Nhập đáp án C...
                </p>
                <ComponentCheckbox className="bg-white block border-[#cbd5e1] border-[1.5px] border-solid cursor-pointer relative rounded-[4px] shrink-0 size-[18px]" />
              </div>
              <div className="bg-white border border-[#d6deeb] border-solid content-stretch flex gap-[12px] h-[54px] items-center overflow-clip p-[14px] relative rounded-[14px] shrink-0 w-full" data-node-id="422:88" data-name="Answer input">
                <div className="bg-[#f6f8fc] content-stretch flex items-center justify-center overflow-clip relative rounded-[8px] shrink-0 size-[26px]" data-node-id="422:89" data-name="Answer letter">
                  <p className="[word-break:break-word] font-['Roboto:Bold'] font-bold leading-[normal] relative shrink-0 text-[13px] text-[color:var(--color\/text\/muted,#5f6b84)] whitespace-nowrap" data-node-id="422:90" style={{ fontVariationSettings: '"wdth" 100' }}>
                    D
                  </p>
                </div>
                <p className="[word-break:break-word] flex-[1_0_0] font-['Roboto:Regular'] font-normal leading-[normal] min-w-px relative text-[14px] text-[color:var(--color\/text\/muted,#5f6b84)]" data-node-id="422:91" style={{ fontVariationSettings: '"wdth" 100' }}>
                  Nhập đáp án D...
                </p>
                <ComponentCheckbox className="bg-white block border-[#cbd5e1] border-[1.5px] border-solid cursor-pointer relative rounded-[4px] shrink-0 size-[18px]" />
              </div>
            </div>
            <div className="content-stretch flex flex-col items-start overflow-clip pt-[15px] relative shrink-0 w-full" data-node-id="422:93" data-name="Selection summary">
              <p className="[word-break:break-word] font-['Roboto:Medium'] font-medium leading-[14px] relative shrink-0 text-[12px] text-[color:var(--color\/text\/muted,#5f6b84)] w-full" data-node-id="422:94" style={{ fontVariationSettings: '"wdth" 100' }}>
                Chọn đáp án đúng sau khi nhập nội dung.
              </p>
            </div>
          </div>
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
