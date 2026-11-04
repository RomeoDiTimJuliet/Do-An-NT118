const assetPathPrefix = "https://www.figma.com/api/mcp/asset/13b1735a-5386-4b8e-98d8-4e5b47020388";
const imgIconChevronLeft = `${assetPathPrefix}/d1a70.svg`;

type FlowScreen408BFlowProps = {
  className?: string;
  marked?: boolean;
};

function FlowScreen408BFlow({ className, marked = false }: FlowScreen408BFlowProps) {
  const isMarked = marked;
  return (
    <div className={className || "bg-[rgba(255,255,255,0)] h-[463px] relative w-[345px]"} id={isMarked ? "node-422_3711" : "node-422_3696"}>
      <div className="absolute bg-white border border-[#e2e8f0] border-solid h-[125px] left-0 overflow-clip rounded-[16px] top-0 w-[345px]" id={isMarked ? "node-422_3712" : "node-422_3697"} data-name="Card / Câu hỏi số 50">
        <div className={`absolute h-[93px] left-[12px] rounded-[2px] top-[15px] w-[4px] ${isMarked ? "bg-[#f59e0b]" : "bg-[#6158ef]"}`} id={isMarked ? "node-422_3713" : "node-422_3698"} data-name="Accent" />
        <p className="[word-break:break-word] absolute font-['Roboto:Medium'] font-medium leading-[normal] left-[27px] text-[#0f172a] text-[14px] top-[13px] whitespace-nowrap" id={isMarked ? "node-422_3714" : "node-422_3699"} style={{ fontVariationSettings: '"wdth" 100' }}>
          Câu hỏi số 50
        </p>
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[27px] text-[#475569] text-[12px] top-[41px] w-[295px]" id={isMarked ? "node-422_3715" : "node-422_3700"} style={{ fontVariationSettings: '"wdth" 100' }}>
          Giao thức nào sau đây dùng để phân giải địa chỉ IP thành địa chỉ MAC trong mạng cục bộ?
        </p>
      </div>
      <div className="absolute bg-[#edebff] border-[#6158ef] border-[1.5px] border-solid h-[54px] left-0 overflow-clip rounded-[12px] top-[141px] w-[345px]" id={isMarked ? "node-422_3716" : "node-422_3701"} data-name="Option 0">
        <p className="[word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[14.5px] text-[#0f172a] text-[14px] top-[16.5px] whitespace-nowrap" id={isMarked ? "node-422_3717" : "node-422_3702"} style={{ fontVariationSettings: '"wdth" 100' }}>
          A. ARP (Address Resolution Protocol)
        </p>
      </div>
      <div className="absolute bg-white border border-[#e5eaf3] border-solid h-[54px] left-0 overflow-clip rounded-[12px] top-[205px] w-[345px]" id={isMarked ? "node-422_3718" : "node-422_3703"} data-name="Option 1">
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[15px] text-[#475569] text-[14px] top-[17px] whitespace-nowrap" id={isMarked ? "node-422_3719" : "node-422_3704"} style={{ fontVariationSettings: '"wdth" 100' }}>
          B. RARP
        </p>
      </div>
      <div className="absolute bg-white border border-[#e5eaf3] border-solid h-[54px] left-0 overflow-clip rounded-[12px] top-[269px] w-[345px]" id={isMarked ? "node-422_3720" : "node-422_3705"} data-name="Option 2">
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[15px] text-[#475569] text-[14px] top-[17px] whitespace-nowrap" id={isMarked ? "node-422_3721" : "node-422_3706"} style={{ fontVariationSettings: '"wdth" 100' }}>
          C. DHCP
        </p>
      </div>
      <div className="absolute bg-white border border-[#e5eaf3] border-solid h-[54px] left-0 overflow-clip rounded-[12px] top-[333px] w-[345px]" id={isMarked ? "node-422_3722" : "node-422_3707"} data-name="Option 3">
        <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[15px] text-[#475569] text-[14px] top-[17px] whitespace-nowrap" id={isMarked ? "node-422_3723" : "node-422_3708"} style={{ fontVariationSettings: '"wdth" 100' }}>
          D. DNS
        </p>
      </div>
      <button className={`absolute block cursor-pointer h-[48px] left-0 overflow-clip rounded-[14px] top-[415px] w-[345px] ${isMarked ? "bg-[#fef3c7] border-[#f59e0b] border-[1.5px] border-solid" : "bg-[#fff2de]"}`} id={isMarked ? "node-422_3724" : "node-422_3709"} data-name="CTA / Đánh dấu câu hỏi">
        <p className={`-translate-x-1/2 [word-break:break-word] absolute font-["Roboto:Bold"] font-bold h-[18px] leading-[normal] text-[14px] text-center w-[345px] whitespace-pre-wrap ${isMarked ? "left-[171px] text-[#b45309] top-[13.5px]" : "left-[172.5px] text-[#95651a] top-[15px]"}`} id={isMarked ? "node-422_3725" : "node-422_3710"} style={{ fontVariationSettings: '"wdth" 100' }}>
          {isMarked ? "★  Đã đánh dấu câu hỏi" : "☆  Đánh dấu câu hỏi"}
        </p>
      </button>
    </div>
  );
}

export default function Screen408BLamBaiKimTraCau5050() {
  return (
    <div className="bg-[#f6f8fd] overflow-clip relative rounded-[28px] size-full" data-node-id="422:3639" data-name="SCREEN 4 | 08b • Làm bài kiểm tra (Câu 50/50)">
      <p className="[word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[24px] text-[#19243e] text-[13px] top-[10px] w-[65px]" data-node-id="422:3640" style={{ fontVariationSettings: '"wdth" 100' }}>
        9:41
      </p>
      <div className="absolute left-[30.5px] size-[20px] top-[59px]" data-node-id="422:3641" data-name="Icon / chevron-left">
        <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconChevronLeft} />
      </div>
      <p className="[word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[60px] text-[#19243e] text-[22px] top-[54px] w-[302px]" data-node-id="422:3643" style={{ fontVariationSettings: '"wdth" 100' }}>
        Làm bài kiểm tra
      </p>
      <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[24px] text-[12px] text-[color:var(--color\/text\/muted,#5f6b84)] top-[94px] w-[342px]" data-node-id="422:3644" style={{ fontVariationSettings: '"wdth" 100' }}>
        Trắc nghiệm / tự luận
      </p>
      <div className="absolute bg-[#fff2de] h-[26px] left-[276px] rounded-[13px] top-[143px] w-[86px]" data-node-id="422:3645" data-name="Pill ⏱ 28:16" />
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Medium'] font-medium leading-[normal] left-[319px] text-[#aa7926] text-[14px] text-center top-[148px] w-[80px]" data-node-id="422:3646" style={{ fontVariationSettings: '"wdth" 100' }}>{` 01:45`}</p>
      <p className="[word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[24px] text-[#19243e] text-[17px] top-[143px] w-[170px]" data-node-id="422:3647" style={{ fontVariationSettings: '"wdth" 100' }}>
        Câu 50 / 50
      </p>
      <div className="absolute bg-[#e5eaf3] h-[8px] left-[24px] rounded-[4px] top-[187px] w-[345px]" data-node-id="422:3648" data-name="Rectangle" />
      <div className="absolute bg-[#6158ef] h-[8px] left-[24px] rounded-[4px] top-[187px] w-[345px]" data-node-id="422:3649" data-name="Rectangle" />
      <div className="absolute bg-[#edebff] h-[48px] left-[24px] rounded-[14px] top-[698px] w-[165px]" data-node-id="422:3650" data-name="CTA / Danh sách câu hỏi  ▦" />
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[106.5px] text-[#6158ef] text-[14px] text-center top-[712.5px] w-[149px]" data-node-id="422:3651" style={{ fontVariationSettings: '"wdth" 100' }}>
        Danh sách câu hỏi
      </p>
      <a className="absolute bg-[#6158ef] block cursor-pointer h-[48px] left-[205px] rounded-[14px] top-[698px] w-[164px]" data-node-id="422:3652" data-name="CTA / Nộp bài" />
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[287px] text-[14px] text-center text-white top-[712.5px] w-[148px]" data-node-id="422:3653" style={{ fontVariationSettings: '"wdth" 100' }}>
        Nộp bài
      </p>
      <a className="absolute bg-[rgba(255,255,255,0)] block cursor-pointer h-[48px] left-[24px] top-[698px] w-[165px]" data-node-id="422:3654" data-name="PROTOTYPE / Danh sách câu hỏi" />
      <a className="absolute bg-[rgba(255,255,255,0)] block cursor-pointer h-[48px] left-[205px] top-[698px] w-[164px]" data-node-id="422:3655" data-name="PROTOTYPE / Nộp bài minh họa" />
      <div className="absolute bg-[rgba(255,255,255,0)] left-[13px] size-[48px] top-[44.5px]" data-node-id="422:3656" data-name="PROTOTYPE / Back về module" />
      <FlowScreen408BFlow className="absolute bg-[rgba(255,255,255,0)] h-[463px] left-[24px] top-[218px] w-[345px]" />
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
